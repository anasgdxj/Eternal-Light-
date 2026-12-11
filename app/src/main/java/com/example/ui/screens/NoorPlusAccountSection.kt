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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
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

private const val NOOR_MEMBERSHIP_API = "https://noor-alabad.pages.dev/api/membership/entitlement"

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
                if (expiry.isNullOrBlank()) {
                    null
                } else {
                    NoorEntitlementUi(plan = plan, status = status, expiresAt = expiry)
                }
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

    return withContext(Dispatchers.IO) {
        val connection = (URL(NOOR_MEMBERSHIP_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-store")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("Membership endpoint returned HTTP $code")
            }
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
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var accountEmail by remember { mutableStateOf(auth.currentUser?.email) }
    var entitlement by remember { mutableStateOf(NoorEntitlementUi()) }
    var entitlementUnavailable by remember { mutableStateOf(false) }
    var entitlementLoading by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("") }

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

    LaunchedEffect(accountEmail) {
        if (accountEmail != null) {
            refreshEntitlement()
        } else {
            entitlement = NoorEntitlementUi()
            entitlementUnavailable = false
            entitlementLoading = false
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
                "تسجيل الدخول اختياري. جميع خدمات نور الأساسية مجانية ولا تحتاج إلى حساب.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (accountEmail == null) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("البريد الإلكتروني") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("كلمة المرور") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !busy && email.isNotBlank() && password.length >= 6,
                        onClick = {
                            scope.launch {
                                busy = true
                                feedback = ""
                                try {
                                    auth.signInWithEmailAndPassword(email.trim(), password).awaitResult()
                                    accountEmail = auth.currentUser?.email
                                    password = ""
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    feedback = "تعذر تسجيل الدخول. تحقق من البريد وكلمة المرور."
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("تسجيل الدخول") }
                    OutlinedButton(
                        enabled = !busy && email.isNotBlank() && password.length >= 6,
                        onClick = {
                            scope.launch {
                                busy = true
                                feedback = ""
                                try {
                                    auth.createUserWithEmailAndPassword(email.trim(), password).awaitResult()
                                    accountEmail = auth.currentUser?.email
                                    password = ""
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    feedback = "تعذر إنشاء الحساب. قد يكون البريد مستخدماً أو البيانات غير صالحة."
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("إنشاء حساب") }
                }
            } else {
                Text("الحساب: $accountEmail", style = MaterialTheme.typography.bodyMedium)

                when {
                    entitlementLoading -> {
                        Text("جارٍ التحقق من حالة العضوية…", style = MaterialTheme.typography.bodyMedium)
                    }

                    entitlementUnavailable -> {
                        Text(
                            "تعذر التحقق من حالة العضوية الآن. أعد المحاولة لاحقاً؛ لن تتأثر الخدمات المجانية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    entitlement.status == "active" -> {
                        Text(
                            when (entitlement.plan) {
                                "plus_monthly" -> "عضوية Noor PLUS الشهرية مفعّلة"
                                "plus_yearly" -> "عضوية Noor PLUS السنوية مفعّلة"
                                "plus_lifetime" -> "عضوية Noor PLUS مدى الحياة مفعّلة"
                                else -> "عضوية Noor PLUS مفعّلة"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    else -> {
                        Text("الخطة الحالية: مجانية", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "لم يتم العثور على عضوية PLUS مفعّلة. ستبقى جميع الخدمات الأساسية متاحة مجاناً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !busy && !entitlementLoading,
                        onClick = {
                            scope.launch {
                                refreshEntitlement()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("تحديث الحالة") }
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            auth.signOut()
                            accountEmail = null
                            entitlement = NoorEntitlementUi()
                            entitlementUnavailable = false
                            entitlementLoading = false
                            feedback = "تم تسجيل الخروج."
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
