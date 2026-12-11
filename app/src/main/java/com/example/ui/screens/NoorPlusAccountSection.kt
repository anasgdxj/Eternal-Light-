package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.example.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume


internal data class NoorEntitlementUi(
    val plan: String = "free",
    val status: String = "inactive",
    val expiresAt: String? = null
)

internal fun parseNoorEntitlementResponse(body: String): NoorEntitlementUi? {
    return try {
        val json = JSONObject(body)
        val plan = json.optString("plan", "")
        val status = json.optString("status", "")
        val expiryValue = json.opt("expiresAt")

        when {
            plan == "free" && status == "inactive" && expiryValue == JSONObject.NULL ->
                NoorEntitlementUi()

            plan in setOf("plus_monthly", "plus_yearly") && status == "active" -> {
                val expiry = expiryValue as? String
                if (expiry.isNullOrBlank()) null
                else NoorEntitlementUi(plan = plan, status = status, expiresAt = expiry)
            }

            plan == "plus_lifetime" && status == "active" && expiryValue == JSONObject.NULL ->
                NoorEntitlementUi(plan = plan, status = status)

            else -> null
        }
    } catch (_: Exception) {
        null
    }
}

private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitResult(): T =
    suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            if (!continuation.isActive) return@addOnCompleteListener
            if (task.isSuccessful) {
                continuation.resume(task.result)
            } else {
                continuation.resumeWith(
                    Result.failure(task.exception ?: IllegalStateException("Firebase operation failed"))
                )
            }
        }
    }

private suspend fun fetchNoorEntitlement(auth: FirebaseAuth): NoorEntitlementUi {
    val user = auth.currentUser ?: throw IllegalStateException("No authenticated Firebase user")
    val token = user.getIdToken(false).awaitResult().token
        ?: throw IllegalStateException("Firebase ID token is unavailable")

    val endpoint = try {
        URL(BuildConfig.NOOR_MEMBERSHIP_API_URL.trim())
    } catch (_: Exception) {
        throw IOException("Membership API endpoint is invalid")
    }
    if (!endpoint.protocol.equals("https", ignoreCase = true) ||
        endpoint.host.isBlank() ||
        endpoint.userInfo != null
    ) {
        throw IOException("Membership API endpoint must use HTTPS")
    }

    return withContext(Dispatchers.IO) {
        val connection = (endpoint.openConnection() as? HttpURLConnection)
            ?: throw IOException("Membership API endpoint is unsupported")
        connection.apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            instanceFollowRedirects = false
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-store")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("Membership endpoint returned HTTP $code")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseNoorEntitlementResponse(body)
                ?: throw IOException("Membership endpoint returned an invalid response")
        } finally {
            connection.disconnect()
        }
    }
}

@Composable
fun NoorPlusAccountSection() {
    val auth = remember { FirebaseAuth.getInstance() }
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()
    var accountUid by remember { mutableStateOf(auth.currentUser?.uid) }
    var accountLabel by remember {
        mutableStateOf(auth.currentUser?.displayName ?: auth.currentUser?.email ?: "")
    }
    var entitlement by remember { mutableStateOf(NoorEntitlementUi()) }
    var entitlementUnavailable by remember { mutableStateOf(false) }
    var entitlementLoading by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("") }
    val googleConfigured = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    suspend fun refreshEntitlement() {
        entitlementLoading = true
        entitlementUnavailable = false
        entitlement = NoorEntitlementUi()
        try {
            entitlement = fetchNoorEntitlement(auth)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            entitlementUnavailable = true
        } finally {
            entitlementLoading = false
        }
    }

    LaunchedEffect(accountUid) {
        if (accountUid != null) refreshEntitlement()
        else {
            entitlement = NoorEntitlementUi()
            entitlementUnavailable = false
            entitlementLoading = false
        }
    }

    suspend fun signInWithGoogle() {
        if (!googleConfigured) {
            feedback = "إعداد Google غير مكتمل. أضف Web Client ID في إعدادات المشروع أولاً."
            return
        }

        busy = true
        feedback = ""
        try {
            val googleOption = GetGoogleIdOption.Builder()
                .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()
            val result = credentialManager.getCredential(
                context = context,
                request = request
            )
            val credential = result.credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                throw IllegalStateException("لم يتم استلام بيانات اعتماد Google الصحيحة.")
            }
            val googleToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val firebaseCredential = GoogleAuthProvider.getCredential(googleToken, null)
            val authResult = auth.signInWithCredential(firebaseCredential).awaitResult()
            val user = authResult.user ?: auth.currentUser
                ?: throw IllegalStateException("تعذر إنشاء جلسة Firebase.")
            accountUid = user.uid
            accountLabel = user.displayName ?: user.email ?: "حساب Google"
            feedback = "تم تسجيل الدخول باستخدام Google."
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            feedback = "تعذر تسجيل الدخول باستخدام Google. تحقق من إعداد OAuth واتصال الإنترنت ثم أعد المحاولة."
        } finally {
            busy = false
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("حسابك وعضوية Noor PLUS", style = MaterialTheme.typography.titleMedium)
            Text(
                "سجّل الدخول بحساب Google لمزامنة حساب العضوية بين الموقع والتطبيق. تسجيل الدخول اختياري، وجميع الخدمات الأساسية مجانية.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (accountUid == null) {
                Button(
                    enabled = !busy && googleConfigured,
                    onClick = { scope.launch { signInWithGoogle() } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (busy) "جارٍ الاتصال بـ Google…" else "المتابعة باستخدام Google")
                }
                if (!googleConfigured) {
                    Text(
                        "ينتظر التطبيق إعداد Web Client ID من Firebase. لن يعمل تسجيل Google حتى تكتمل هذه الخطوة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text("الحساب: $accountLabel", style = MaterialTheme.typography.bodyMedium)

                when {
                    entitlementLoading ->
                        Text("جارٍ التحقق من حالة العضوية…", style = MaterialTheme.typography.bodyMedium)

                    entitlementUnavailable ->
                        Text(
                            "تعذر التحقق من حالة العضوية الآن. أعد المحاولة لاحقاً؛ لن تتأثر الخدمات المجانية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                    entitlement.status == "active" ->
                        Text(
                            when (entitlement.plan) {
                                "plus_monthly" -> "عضوية Noor PLUS الشهرية مفعّلة"
                                "plus_yearly" -> "عضوية Noor PLUS السنوية مفعّلة"
                                "plus_lifetime" -> "عضوية Noor PLUS مدى الحياة مفعّلة"
                                else -> "عضوية Noor PLUS مفعّلة"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )

                    else -> {
                        Text("الخطة الحالية: مجانية", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "لا توجد عضوية PLUS مفعّلة على هذا الحساب حالياً. تبقى الخدمات الأساسية مجانية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !busy && !entitlementLoading,
                        onClick = { scope.launch { refreshEntitlement() } },
                        modifier = Modifier.weight(1f)
                    ) { Text("تحديث الحالة") }
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                auth.signOut()
                                accountUid = null
                                accountLabel = ""
                                entitlement = NoorEntitlementUi()
                                entitlementUnavailable = false
                                try {
                                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                                } catch (_: Exception) {
                                    // Firebase session is already cleared; next sign-in can still proceed.
                                }
                                feedback = "تم تسجيل الخروج."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("تسجيل الخروج") }
                }
            }

            if (busy) Text("جارٍ تنفيذ الطلب…", style = MaterialTheme.typography.bodySmall)
            if (feedback.isNotBlank()) Text(feedback, style = MaterialTheme.typography.bodySmall)
        }
    }
}
