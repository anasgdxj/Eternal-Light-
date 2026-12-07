package com.example.analytics

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.crashlytics.FirebaseCrashlytics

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

    @Volatile
    private var firebaseReady = false

    private var analytics: FirebaseAnalytics? = null
    private var auth: FirebaseAuth? = null
    private var firestore: FirebaseFirestore? = null
    private var crashlytics: FirebaseCrashlytics? = null
    private var appContext: Context? = null

    @Synchronized
    fun initialize(context: Context) {
        if (initialized) return
        initialized = true
        appContext = context.applicationContext

        try {
            val app = FirebaseApp.initializeApp(context.applicationContext)
            if (app == null) {
                Log.i(TAG, "Firebase is not configured. Telemetry remains disabled.")
                return
            }

            analytics = FirebaseAnalytics.getInstance(context.applicationContext)
            auth = FirebaseAuth.getInstance()
            firestore = FirebaseFirestore.getInstance()
            crashlytics = FirebaseCrashlytics.getInstance()
            firebaseReady = true

            analytics?.setAnalyticsCollectionEnabled(true)
            crashlytics?.setCrashlyticsCollectionEnabled(true)
            analytics?.logEvent(FirebaseAnalytics.Event.APP_OPEN, null)

            ensureAnonymousInstallation()
        } catch (error: Exception) {
            firebaseReady = false
            Log.w(TAG, "Telemetry initialization failed; app continues normally.", error)
        }
    }

    fun refreshHeartbeat() {
        if (!firebaseReady) return
        val uid = auth?.currentUser?.uid ?: return
        safely { upsertInstallation(uid) }
    }

    fun logFeatureOpened(route: String) {
        if (!firebaseReady) return
        val feature = routeToFeature(route)
        val parameters = Bundle().apply {
            putString("feature_name", feature)
            putString("screen_route", route.take(40))
        }
        safely {
            analytics?.logEvent("feature_opened", parameters)
            recordUsageEvent("feature_opened", feature)
        }
    }

    fun logAction(action: String, feature: String) {
        if (!firebaseReady) return
        val safeAction = action.take(40)
        val safeFeature = feature.take(40)
        val parameters = Bundle().apply {
            putString("action_name", safeAction)
            putString("feature_name", safeFeature)
        }
        safely {
            analytics?.logEvent("app_action", parameters)
            recordUsageEvent(safeAction, safeFeature)
        }
    }

    private fun ensureAnonymousInstallation() {
        val currentAuth = auth ?: return
        val existing = currentAuth.currentUser
        if (existing != null) {
            upsertInstallation(existing.uid)
            return
        }

        currentAuth.signInAnonymously()
            .addOnSuccessListener { result ->
                result.user?.uid?.let(::upsertInstallation)
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Anonymous installation registration failed.", error)
                safely { crashlytics?.recordException(error) }
            }
    }

    private fun upsertInstallation(uid: String) {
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
                val values = hashMapOf<String, Any>(
                    "installId" to uid,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "appVersionName" to versionName.take(24),
                    "appVersionCode" to versionCode,
                    "androidSdk" to Build.VERSION.SDK_INT,
                    "deviceModel" to Build.MODEL.orEmpty().take(80),
                    "manufacturer" to Build.MANUFACTURER.orEmpty().take(50),
                    "platform" to "android",
                    "status" to "active"
                )
                if (!snapshot.exists()) {
                    values["firstSeenAt"] = FieldValue.serverTimestamp()
                }
                document.set(values, SetOptions.merge())
                    .addOnFailureListener { error ->
                        Log.w(TAG, "Installation heartbeat could not be saved.", error)
                    }
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Installation record could not be read.", error)
            }
    }

    private fun recordUsageEvent(eventName: String, feature: String) {
        val uid = auth?.currentUser?.uid ?: return
        val database = firestore ?: return
        val event = hashMapOf<String, Any>(
            "installId" to uid,
            "eventName" to eventName.take(40),
            "feature" to feature.take(40),
            "createdAt" to FieldValue.serverTimestamp()
        )
        database.collection(EVENTS).add(event)
            .addOnFailureListener { error ->
                Log.w(TAG, "Usage event could not be saved.", error)
            }
    }

    private fun routeToFeature(route: String): String = when (route) {
        "portal" -> "home"
        "quran" -> "quran"
        "prayer" -> "prayer_qibla"
        "dhikr", "adhkar", "floating_athkar" -> "adhkar"
        "knowledge" -> "islamic_library"
        "journal" -> "journal"
        "settings" -> "settings"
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
