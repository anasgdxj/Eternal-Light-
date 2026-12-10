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

    @Volatile
    private var initialized = false

    private val consentGate = TelemetryConsentGate()

    private var analytics: FirebaseAnalytics? = null
    private var auth: FirebaseAuth? = null
    private var firestore: FirebaseFirestore? = null
    private var crashlytics: FirebaseCrashlytics? = null
    private var appContext: Context? = null
    @Volatile private var operationalRegistrationInFlight = false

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
            // Minimal operational registration is separate from optional analytics
            // and crash diagnostics. It records only an anonymous installation ID,
            // platform, app version and server-generated last-seen timestamp.
            ensureOperationalInstallation()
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
        ensureOperationalInstallation()
        val generation = consentGate.currentEnabledGeneration() ?: return
        val uid = auth?.currentUser?.uid ?: return
        safely {
            if (!consentGate.isCurrent(generation)) return@safely
            flushPendingEvents(uid, generation)
            upsertInstallation(uid, generation)
        }
    }

    /**
     * Registers an anonymous app installation for essential service operations.
     * This does not enable Firebase Analytics, Crashlytics, or feature-level events.
     * Only a random Firebase anonymous UID, Android platform, app version and
     * server-generated last-seen timestamp are stored.
     */
    @Synchronized
    private fun ensureOperationalInstallation() {
        val currentAuth = auth ?: return
        val existing = currentAuth.currentUser
        if (existing != null) {
            upsertOperationalInstallation(existing.uid)
            return
        }
        if (operationalRegistrationInFlight) return
        operationalRegistrationInFlight = true
        currentAuth.signInAnonymously()
            .addOnSuccessListener { result ->
                operationalRegistrationInFlight = false
                val uid = result.user?.uid
                if (uid != null) upsertOperationalInstallation(uid)
            }
            .addOnFailureListener { error ->
                operationalRegistrationInFlight = false
                Log.w(TAG, "Operational installation registration failed.", error)
            }
    }

    private fun upsertOperationalInstallation(uid: String) {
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
        val values = hashMapOf<String, Any>(
            "installId" to uid,
            "platform" to "android",
            "lastSeenAt" to FieldValue.serverTimestamp(),
            "appVersionName" to versionName.take(24),
            "appVersionCode" to versionCode,
            "status" to "active"
        )
        database.collection(INSTALLATIONS)
            .document(uid)
            .set(values, SetOptions.merge())
            .addOnSuccessListener {
                Log.i(TAG, "Operational installation heartbeat synced.")
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Operational installation heartbeat failed.", error)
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
        val safeAction = action.trim().take(40)
        if (safeAction.isEmpty()) return
        val safeFeature = feature.trim().take(40).ifEmpty { "other" }
        val parameters = Bundle().apply {
            putString("action_name", safeAction)
            putString("feature_name", safeFeature)
        }
        safely {
            if (!consentGate.isCurrent(generation)) return@safely
            analytics?.logEvent("app_action", parameters)
            recordUsageEvent(safeAction, safeFeature, generation)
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

        /*
         * Use an idempotent merge write instead of reading the document first.
         * A read-before-write adds an extra permission/network dependency and can
         * prevent a new installation from ever being registered. The document ID
         * is the Firebase anonymous UID, so retries update the same installation.
         *
         * firstSeenAt is intentionally not rewritten here; existing values remain
         * intact. New records are counted by the collection itself and use
         * lastSeenAt for active-device windows.
         */
        val values = hashMapOf<String, Any>(
            "installId" to uid,
            "platform" to "android",
            "lastSeenAt" to FieldValue.serverTimestamp(),
            "appVersionName" to versionName.take(24),
            "appVersionCode" to versionCode,
            "androidSdk" to Build.VERSION.SDK_INT,
            "deviceModel" to Build.MODEL.orEmpty().take(80),
            "manufacturer" to Build.MANUFACTURER.orEmpty().take(50),
            "status" to "active"
        )

        if (!consentGate.isCurrent(generation)) return
        database.collection(INSTALLATIONS)
            .document(uid)
            .set(values, SetOptions.merge())
            .addOnSuccessListener {
                if (consentGate.isCurrent(generation)) {
                    Log.i(TAG, "Installation heartbeat synced to Firestore.")
                }
            }
            .addOnFailureListener { error ->
                if (!consentGate.isCurrent(generation)) return@addOnFailureListener
                Log.e(
                    TAG,
                    "Installation heartbeat write failed: ${error.javaClass.simpleName}: ${error.message}",
                    error
                )
                safely {
                    if (consentGate.isCurrent(generation)) {
                        crashlytics?.recordException(error)
                    }
                }
            }
    }

    private fun recordUsageEvent(eventName: String, feature: String, generation: Long) {
        if (!consentGate.isCurrent(generation)) return
        val safeEventName = eventName.trim().take(40)
        if (safeEventName.isEmpty()) return
        val safeFeature = feature.trim().take(40).ifEmpty { "other" }

        val uid = auth?.currentUser?.uid
        if (uid == null) {
            synchronized(queueLock) {
                if (!consentGate.isCurrent(generation)) return@synchronized
                while (pendingEvents.size >= MAX_PENDING_EVENTS) {
                    pendingEvents.removeFirst()
                }
                pendingEvents.addLast(safeEventName to safeFeature)
            }
            return
        }

        writeUsageEvent(uid = uid, eventName = safeEventName, feature = safeFeature, generation = generation)
    }

    private fun flushPendingEvents(uid: String, generation: Long) {
        if (!consentGate.isCurrent(generation)) return
        val drained = synchronized(queueLock) {
            if (!consentGate.isCurrent(generation) || pendingEvents.isEmpty()) {
                emptyList()
            } else {
                pendingEvents.toList().also { pendingEvents.clear() }
            }
        }
        drained.forEach { (eventName, feature) ->
            if (!consentGate.isCurrent(generation)) return@forEach
            writeUsageEvent(uid = uid, eventName = eventName, feature = feature, generation = generation)
        }
    }

    private fun writeUsageEvent(uid: String, eventName: String, feature: String, generation: Long) {
        if (!consentGate.isCurrent(generation)) return
        val database = firestore ?: return
        val event = hashMapOf<String, Any>(
            "installId" to uid,
            "eventName" to eventName.take(40),
            "feature" to feature.take(40),
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (!consentGate.isCurrent(generation)) return
        database.collection(EVENTS).add(event)
            .addOnFailureListener { error ->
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
