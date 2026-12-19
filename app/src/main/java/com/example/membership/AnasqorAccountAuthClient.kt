package com.example.membership

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Isolated Firebase Authentication client for unified ANASQOR user accounts.
 *
 * Uses a secondary named FirebaseApp ("anasqor_account") pointing at the same
 * Firebase project options from google-services.json so user account sign-in/out
 * never collides with NoorTelemetry's anonymous installation registration.
 */
class AnasqorAccountAuthClient(private val context: Context) {

    private val accountAuth: FirebaseAuth? by lazy {
        runCatching {
            val defaultApp = FirebaseApp.initializeApp(context.applicationContext) ?: return@runCatching null
            val existing = FirebaseApp.getApps(context.applicationContext)
                .firstOrNull { it.name == ACCOUNT_APP_NAME }
            val accountApp = existing ?: FirebaseApp.initializeApp(
                context.applicationContext,
                defaultApp.options,
                ACCOUNT_APP_NAME
            )
            FirebaseAuth.getInstance(accountApp)
        }.onFailure { err ->
            Log.w(TAG, "Unable to initialize account FirebaseAuth instance.", err)
        }.getOrNull()
    }

    fun isSignedIn(): Boolean = accountAuth?.currentUser != null

    fun currentUid(): String = accountAuth?.currentUser?.uid.orEmpty()

    fun currentEmail(): String = accountAuth?.currentUser?.email.orEmpty()

    fun currentDisplayName(): String = accountAuth?.currentUser?.displayName.orEmpty()

    suspend fun getFreshIdToken(forceRefresh: Boolean = true): String? {
        val user = accountAuth?.currentUser ?: return null
        return suspendCancellableCoroutine { cont ->
            user.getIdToken(forceRefresh)
                .addOnSuccessListener { result -> cont.resume(result.token) }
                .addOnFailureListener { err -> cont.resumeWithException(err) }
        }
    }

    suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        require(email.isNotBlank()) { "Email address is required." }
        require(password.isNotBlank()) { "Password is required." }
        val auth = accountAuth ?: error("Firebase is not configured.")
        suspendCancellableCoroutine<Unit> { cont ->
            auth.signInWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { err -> cont.resumeWithException(err) }
        }
    }

    suspend fun signUp(email: String, password: String, displayName: String): Result<Unit> = runCatching {
        require(email.isNotBlank()) { "Email address is required." }
        require(password.length >= 6) { "Password must contain at least 6 characters." }
        val auth = accountAuth ?: error("Firebase is not configured.")
        suspendCancellableCoroutine<Unit> { cont ->
            auth.createUserWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener { result ->
                    val user = result.user
                    if (user == null || displayName.isBlank()) {
                        cont.resume(Unit)
                    } else {
                        val profile = UserProfileChangeRequest.Builder()
                            .setDisplayName(displayName.trim())
                            .build()
                        user.updateProfile(profile)
                            .addOnSuccessListener { cont.resume(Unit) }
                            .addOnFailureListener { err -> cont.resumeWithException(err) }
                    }
                }
                .addOnFailureListener { err -> cont.resumeWithException(err) }
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        require(email.isNotBlank()) { "Email address is required." }
        val auth = accountAuth ?: error("Firebase is not configured.")
        suspendCancellableCoroutine<Unit> { cont ->
            auth.sendPasswordResetEmail(email.trim())
                .addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { err -> cont.resumeWithException(err) }
        }
    }

    suspend fun signInWithGoogleIdToken(idToken: String): Result<Unit> = runCatching {
        require(idToken.isNotBlank()) { "Google did not return a valid identity token." }
        val auth = accountAuth ?: error("Firebase is not configured.")
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        suspendCancellableCoroutine<Unit> { cont ->
            auth.signInWithCredential(credential)
                .addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { err -> cont.resumeWithException(err) }
        }
    }

    fun signOut() {
        runCatching { accountAuth?.signOut() }
    }

    companion object {
        private const val TAG = "AnasqorAccountAuth"
        private const val ACCOUNT_APP_NAME = "anasqor_account"
    }
}
