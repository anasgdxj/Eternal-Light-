package com.example.analytics

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

/**
 * Privacy-conscious telemetry for Noor Forever.
 *
 * A Firebase anonymous UID identifies an installation, not a person. No name,
 * email, phone number, precise location, contacts, or Quran reading content is sent.
 * All Firebase work is best-effort and must never interrupt app functionality.
 */
object NoorTelemetry {
    private const val TAG = "NoorTelemetry"
    private const val INSTALLATIONS = "installations"
    private const val EVENTS = "usage_events"
    private const val RATE_LIMITS = "usage_rate_limits"

    private val allowedFeatures = setOf(
        "home", "quran", "prayer_qibla", "adhkar", "islamic_library",
        "journal", "settings", "smart_tv", "other"
    )
    private val allowedActions = setOf(
        "bookmark_added", "bookmark_removed", "audio_played",
        "audio_paused", "dhikr_completed", "tv_launcher_opened"
    )

    @Volatile
    private var initialized = false

    private val consentGate = TelemetryConsentGate()

    private var analytics: FirebaseAnalytics? = null
    private var auth: FirebaseAuth? = null
    private var firestore: FirebaseFirestore? = null
    private var crashlytics: FirebaseCrashlytics? = null
    private var appContext: Context? = null

    private const val MAX_PENDING_EVENTS = 24
    private val queueLock = Any()
    private val pendingEvents = ArrayDeque<Pair<String, String>>(MAX_PENDING_EVENTS)

    @Synchronized
    fun initialize(context: Context) {
        if (initialized) return
        initialized = true
        appContext = context.applicationContext

        try {
            val app = FirebaseApp.initializeApp(context.applicationContext)
            if (app == null) {
                Log.i(TAG, "Firebase is not configured. Telemetry remains disabled.")
                consentGate.setEnabled(false)
                return
            }

            analytics = FirebaseAnalytics.getInstance(context.applicationContext)
            auth = FirebaseAuth.getInstance()
            firestore = FirebaseFirestore.getInstance()
            crashlytics = FirebaseCrashlytics.getInstance()

            // Privacy by default: diagnostics and usage analytics stay disabled until
            // the user explicitly enables them in the app settings.
            analytics?.setAnalyticsCollectionEnabled(false)
            crashlytics?.setCrashlyticsCollectionEnabled(false)
            consentGate.setEnabled(false)
        } catch (error: Exception) {
            consentGate.setEnabled(false)
            Log.w(TAG, "Telemetry initialization failed; app continues normally.", error)
        }
    }

    @Synchronized
    fun setCollectionEnabled(enabled: Boolean) {
        if (!initialized) {
            val context = appContext ?: return
            initialize(context)
        }

        val generation = consentGate.setEnabled(enabled)
        if (!enabled) {
            synchronized(queueLock) {
                pendingEvents.clear()
            }
        }

        val analyticsInstance = analytics
        val crashlyticsInstance = crashlytics
        if (analyticsInstance == null && crashlyticsInstance == null) return

        safely {
            analyticsInstance?.setAnalyticsCollectionEnabled(enabled)
            crashlyticsInstance?.setCrashlyticsCollectionEnabled(enabled)
            if (enabled && consentGate.isCurrent(generation)) {
                analyticsInstance?.logEvent(FirebaseAnalytics.Event.APP_OPEN, null)
                ensureAnonymousInstallation(generation)
            }
        }
        Log.i(TAG, if (enabled) "Optional diagnostics enabled by user." else "Optional diagnostics disabled by user.")
    }

    fun refreshHeartbeat() {
        val generation = consentGate.currentEnabledGeneration() ?: return
        val uid = auth?.currentUser?.uid ?: return
        safely {
            if (!consentGate.isCurrent(generation)) return@safely
            flushPendingEvents(uid, generation)
            upsertInstallation(uid, generation)
        }
    }

    fun logFeatureOpened(route: String) {
        val generation = consentGate.currentEnabledGeneration() ?: return
        val feature = routeToFeature(route)
        val parameters = Bundle().apply {
            putString("feature_name", feature)
        }
        safely {
            if (!consentGate.isCurrent(generation)) return@safely
            analytics?.logEvent("feature_opened", parameters)
            recordUsageEvent("feature_opened", feature, generation)
        }
    }

    fun logAction(action: String, feature: String) {
        val generation = consentGate.currentEnabledGeneration() ?: return
        val safeAction = action.trim().lowercase()
        if (safeAction !in allowedActions) return
        val safeFeature = feature.trim().lowercase()
            .takeIf { it in allowedFeatures } ?: "other"
        val parameters = Bundle().apply {
            putString("action_name", safeAction)
            putString("feature_name", safeFeature)
        }
        safely {
            if (!consentGate.isCurrent(generation)) return@safely
            // Detailed actions stay in Firebase Analytics; Firestore stores only
            // coarse feature-open events to minimize retained user activity data.
            analytics?.logEvent("app_action", parameters)
        }
    }

    private fun ensureAnonymousInstallation(generation: Long) {
        if (!consentGate.isCurrent(generation)) return
        val currentAuth = auth ?: return
        val existing = currentAuth.currentUser
        if (existing != null) {
            flushPendingEvents(existing.uid, generation)
            upsertInstallation(existing.uid, generation)
            return
        }

        currentAuth.signInAnonymously()
            .addOnSuccessListener { result ->
                if (!consentGate.isCurrent(generation)) return@addOnSuccessListener
                val uid = result.user?.uid ?: return@addOnSuccessListener
                flushPendingEvents(uid, generation)
                upsertInstallation(uid, generation)
            }
            .addOnFailureListener { error ->
                if (!consentGate.isCurrent(generation)) return@addOnFailureListener
                Log.w(TAG, "Anonymous installation registration failed.", error)
                safely {
                    if (consentGate.isCurrent(generation)) {
                        crashlytics?.recordException(error)
                    }
                }
            }
    }

    private fun upsertInstallation(uid: String, generation: Long) {
        if (!consentGate.isCurrent(generation)) return
        val context = appContext ?: return
        val database = firestore ?: return
        val packageInfo = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val versionName = packageInfo?.versionName ?: "unknown"
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo?.longVersionCode ?: 0L
        } else {
            @Suppress("DEPRECATION")
            packageInfo?.versionCode?.toLong() ?: 0L
        }

        val document = database.collection(INSTALLATIONS).document(uid)
        document.get()
            .addOnSuccessListener { snapshot ->
                if (!consentGate.isCurrent(generation)) return@addOnSuccessListener
                val values = hashMapOf<String, Any>(
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "appVersionName" to versionName.take(24),
                    "appVersionCode" to versionCode.coerceIn(0L, Int.MAX_VALUE.toLong()),
                    "androidSdk" to Build.VERSION.SDK_INT.coerceIn(24, 100),
                    "status" to "active"
                )
                if (!snapshot.exists()) {
                    values["installId"] = uid
                    values["platform"] = "android"
                    values["firstSeenAt"] = FieldValue.serverTimestamp()
                } else {
                    // Retire hardware identifiers collected by older app builds.
                    values["deviceModel"] = FieldValue.delete()
                    values["manufacturer"] = FieldValue.delete()
                }
                if (!consentGate.isCurrent(generation)) return@addOnSuccessListener
                document.set(values, SetOptions.merge())
                    .addOnFailureListener { error ->
                        Log.w(TAG, "Installation heartbeat could not be saved.", error)
                    }
            }
            .addOnFailureListener { error ->
                if (consentGate.isCurrent(generation)) {
                    Log.w(TAG, "Installation record could not be read.", error)
                }
            }
    }

    private fun recordUsageEvent(eventName: String, feature: String, generation: Long) {
        if (!consentGate.isCurrent(generation) || eventName != "feature_opened") return
        val safeFeature = feature.trim().lowercase()
            .takeIf { it in allowedFeatures } ?: "other"

        val uid = auth?.currentUser?.uid
        if (uid == null) {
            synchronized(queueLock) {
                if (!consentGate.isCurrent(generation)) return@synchronized
                while (pendingEvents.size >= MAX_PENDING_EVENTS) {
                    pendingEvents.removeFirst()
                }
                pendingEvents.addLast("feature_opened" to safeFeature)
            }
            return
        }

        writeUsageEvent(uid = uid, eventName = "feature_opened", feature = safeFeature, generation = generation)
    }

    private fun flushPendingEvents(uid: String, generation: Long) {
        if (!consentGate.isCurrent(generation)) return
        val latestPending = synchronized(queueLock) {
            if (!consentGate.isCurrent(generation) || pendingEvents.isEmpty()) {
                null
            } else {
                pendingEvents.removeLast().also { pendingEvents.clear() }
            }
        }
        latestPending?.let { (eventName, feature) ->
            if (consentGate.isCurrent(generation)) {
                writeUsageEvent(uid = uid, eventName = eventName, feature = feature, generation = generation)
            }
        }
    }

    private fun writeUsageEvent(uid: String, eventName: String, feature: String, generation: Long) {
        if (!consentGate.isCurrent(generation) || eventName != "feature_opened") return
        val database = firestore ?: return
        val safeFeature = feature.takeIf { it in allowedFeatures } ?: return
        val eventRef = database.collection(EVENTS).document()
        val rateLimitRef = database.collection(RATE_LIMITS).document(uid)
        val timestamp = FieldValue.serverTimestamp()
        val event = hashMapOf<String, Any>(
            "installId" to uid,
            "eventName" to "feature_opened",
            "feature" to safeFeature,
            "createdAt" to timestamp
        )
        val rateLimit = hashMapOf<String, Any>(
            "lastEventAt" to timestamp,
            "lastEventId" to eventRef.id
        )
        if (!consentGate.isCurrent(generation)) return

        // The batch and Firestore getAfter() rules make the one-event-per-second
        // limit atomic and independent of the device clock.
        database.runBatch { batch ->
            batch.set(eventRef, event)
            batch.set(rateLimitRef, rateLimit)
        }.addOnFailureListener { error ->
            Log.w(TAG, "Usage event could not be saved.", error)
        }
    }

    internal fun routeToFeature(route: String): String = when (route) {
        "portal" -> "home"
        "quran", "quran_resume", "quran_juz", "quran_favorites", "quran_recitations" -> "quran"
        "prayer" -> "prayer_qibla"
        "dhikr", "adhkar", "adhkar_morning", "adhkar_evening", "adhkar_prayer", "adhkar_sleep", "adhkar_dua", "floating_athkar" -> "adhkar"
        "knowledge" -> "islamic_library"
        "journal" -> "journal"
        "settings" -> "settings"
        "tv", "smart_tv" -> "smart_tv"
        else -> "other"
    }

    private inline fun safely(block: () -> Unit) {
        try {
            block()
        } catch (error: Exception) {
            Log.w(TAG, "Telemetry event was skipped.", error)
        }
    }
}
