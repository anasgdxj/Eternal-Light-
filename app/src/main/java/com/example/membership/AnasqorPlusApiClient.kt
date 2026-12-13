package com.example.membership

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

sealed class ApiOutcome<out T> {
    data class Success<T>(val data: T) : ApiOutcome<T>()
    data class HttpError(
        val statusCode: Int,
        val code: String,
        val message: String
    ) : ApiOutcome<Nothing>()
    data class NetworkError(val message: String) : ApiOutcome<Nothing>()
}

data class PlansResponse(
    val plans: List<MembershipPlanInfo>,
    val paymentGateway: PaymentGatewayState
)

data class MembershipMeResponse(
    val snapshot: MembershipAccountSnapshot,
    val paymentGateway: PaymentGatewayState
)

data class CloudSyncFetchResponse(
    val snapshot: CloudSyncPayload?,
    val updatedAt: String?
)

class AnasqorPlusApiClient(
    private val baseUrl: String = DEFAULT_BASE_URL
) {

    suspend fun fetchPlans(): ApiOutcome<PlansResponse> = withContext(Dispatchers.IO) {
        executeRequest(method = "GET", path = "/api/plans", token = null, body = null) { raw ->
            parsePlansResponse(raw)
        }
    }

    suspend fun fetchMembershipMe(idToken: String): ApiOutcome<MembershipMeResponse> = withContext(Dispatchers.IO) {
        executeRequest(method = "GET", path = "/api/membership/me", token = idToken, body = null) { raw ->
            parseMembershipMeResponse(raw)
        }
    }

    suspend fun fetchCloudSync(idToken: String): ApiOutcome<CloudSyncFetchResponse> = withContext(Dispatchers.IO) {
        executeRequest(method = "GET", path = "/api/membership/sync", token = idToken, body = null) { raw ->
            parseCloudSyncFetchResponse(raw)
        }
    }

    suspend fun pushCloudSync(idToken: String, payload: CloudSyncPayload): ApiOutcome<String?> =
        withContext(Dispatchers.IO) {
            val json = encodeCloudSyncPayload(payload)
            executeRequest(
                method = "PUT",
                path = "/api/membership/sync",
                token = idToken,
                body = json
            ) { raw ->
                SimpleJson.parseObject(raw).optStringOrNull("updatedAt")
            }
        }

    suspend fun requestPaymentCheckout(idToken: String, planId: String): ApiOutcome<PaymentGatewayState> =
        withContext(Dispatchers.IO) {
            val bodyJson = """{"planCode":${SimpleJson.quote(planId)}}"""
            executeRequest(
                method = "POST",
                path = "/api/payments/checkout",
                token = idToken,
                body = bodyJson
            ) { raw ->
                val obj = SimpleJson.parseObject(raw)
                parsePaymentGateway(obj.optObj("paymentGateway") ?: obj)
            }
        }

    private inline fun <T> executeRequest(
        method: String,
        path: String,
        token: String?,
        body: String?,
        parser: (String) -> T
    ): ApiOutcome<T> {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(baseUrl.trimEnd('/') + path)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 12_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    outputStream.use { os -> os.write(body.toByteArray(Charsets.UTF_8)) }
                }
            }
            val statusCode = conn.responseCode
            val stream = if (statusCode in 200..299) conn.inputStream else conn.errorStream
            val rawText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (statusCode in 200..299) {
                ApiOutcome.Success(parser(rawText))
            } else {
                val errJson = runCatching { SimpleJson.parseObject(rawText) }.getOrNull()
                val errCode = errJson?.optString("code").orEmpty().ifBlank { "HTTP_$statusCode" }
                val errMessage = errJson?.optString("message").orEmpty()
                    .ifBlank { errJson?.optString("error").orEmpty() }
                    .ifBlank { "HTTP $statusCode" }
                ApiOutcome.HttpError(statusCode = statusCode, code = errCode, message = errMessage)
            }
        } catch (err: Exception) {
            ApiOutcome.NetworkError(err.message ?: "Network error")
        } finally {
            conn?.disconnect()
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://noor-alabad.pages.dev"

        private fun parsePaymentGateway(obj: SimpleJsonObj?): PaymentGatewayState {
            if (obj == null) return PaymentGatewayState()
            val notice = obj.optString("noticeAr").ifBlank {
                obj.optString("notice").ifBlank {
                    obj.optString(
                        "error",
                        "بوابة الدفع معطلة حالياً؛ الترقية متاحة من لوحة الإدارة حتى تفعيل البوابة."
                    )
                }
            }
            return PaymentGatewayState(
                enabled = obj.optBool("enabled", obj.optBool("paymentEnabled", false)),
                mode = obj.optString("mode", "disabled"),
                notice = notice
            )
        }

        fun parsePlansResponse(raw: String): PlansResponse {
            val root = SimpleJson.parseObject(raw)
            val plansArray = root.optArr("plans")
            val plans = buildList {
                for (entry in plansArray) {
                    val item = (entry as? SimpleJsonValue.Obj)?.fields ?: continue
                    val features = buildList {
                        for (elem in item.optArr("features")) {
                            when (elem) {
                                is SimpleJsonValue.Obj -> {
                                    val t = elem.fields.optString("titleAr")
                                        .ifBlank { elem.fields.optString("titleEn") }
                                    if (t.isNotBlank()) add(t)
                                }
                                is SimpleJsonValue.Str -> if (elem.value.isNotBlank()) add(elem.value)
                                else -> Unit
                            }
                        }
                    }
                    val code = item.optString("code").ifBlank { item.optString("id", "free") }
                    val badge = item.optString("badgeAr")
                        .ifBlank { item.optString("badgeText") }
                        .ifBlank { null }
                    add(
                        MembershipPlanInfo(
                            id = code,
                            nameAr = item.optString("nameAr"),
                            nameEn = item.optString("nameEn"),
                            priceCents = item.optInt("priceCents", 0),
                            currency = item.optString("currency", "USD"),
                            durationDays = item.optIntOrNull("durationDays"),
                            badgeText = badge,
                            features = features
                        )
                    )
                }
            }
            return PlansResponse(
                plans = plans,
                paymentGateway = parsePaymentGateway(root.optObj("paymentGateway"))
            )
        }

        private fun defaultPlanNameAr(planCode: String): String = when (planCode.lowercase()) {
            "monthly" -> "نُور الأَبَد بلس شهري"
            "yearly" -> "نُور الأَبَد بلس سنوي"
            "lifetime" -> "نُور الأَبَد بلس دائم"
            else -> "العضوية المجانية"
        }

        private fun defaultPlanNameEn(planCode: String): String = when (planCode.lowercase()) {
            "monthly" -> "Noor Al-Abad Plus Monthly"
            "yearly" -> "Noor Al-Abad Plus Yearly"
            "lifetime" -> "Noor Al-Abad Plus Lifetime"
            else -> "Noor Al-Abad Free"
        }

        fun parseMembershipMeResponse(raw: String): MembershipMeResponse {
            val root = SimpleJson.parseObject(raw)
            val userObj = root.optObj("user") ?: emptyMap()
            val memObj = root.optObj("membership") ?: emptyMap()
            val entObj = root.optObj("entitlements") ?: emptyMap()

            val entitlements = MembershipEntitlements(
                cloudBackupSync = entObj.optBool("cloudBackupSync", false),
                premiumTypographyAndIcons = entObj.optBool("premiumTypographyAndIcons", false),
                allFloatingOverlayStyles = entObj.optBool("allFloatingOverlayStyles", false),
                unlimitedCustomReminders = entObj.optBool("unlimitedCustomReminders", false),
                extendedKhatmahAnalytics = entObj.optBool("extendedKhatmahAnalytics", false),
                plusSupporterBadge = entObj.optBool("plusSupporterBadge", false),
                maxCustomReminders = entObj.optInt("maxCustomReminders", 2),
                maxFloatingOverlayStyles = entObj.optInt("maxFloatingOverlayStyles", 8)
            )

            val planCode = memObj.optString("planCode").ifBlank { memObj.optString("planId", "free") }
            val daysRem = memObj.optIntOrNull("remainingDays") ?: memObj.optIntOrNull("daysRemaining")

            val snapshot = MembershipAccountSnapshot(
                uid = userObj.optString("uid"),
                email = userObj.optString("email"),
                displayName = userObj.optString("displayName"),
                planId = planCode,
                planNameAr = memObj.optString("planNameAr").ifBlank { defaultPlanNameAr(planCode) },
                planNameEn = memObj.optString("planNameEn").ifBlank { defaultPlanNameEn(planCode) },
                effectiveStatus = MembershipEffectiveStatus.fromId(memObj.optString("effectiveStatus", "free")),
                isPlus = memObj.optBool("isPlus", false),
                startedAt = memObj.optStringOrNull("startedAt"),
                expiresAt = memObj.optStringOrNull("expiresAt"),
                daysRemaining = daysRem,
                source = memObj.optString("source", "server"),
                entitlements = entitlements
            )

            return MembershipMeResponse(
                snapshot = snapshot,
                paymentGateway = parsePaymentGateway(root.optObj("paymentGateway"))
            )
        }

        fun encodeCloudSyncPayload(payload: CloudSyncPayload): String = buildString {
            append('{')
            append("\"lastReadSurahId\":${payload.lastReadSurahId.coerceIn(1, 114)},")
            append("\"lastReadAyahNumber\":${payload.lastReadAyahNumber.coerceAtLeast(1)},")
            append("\"khatmahTargetDays\":${payload.khatmahTargetDays.coerceIn(7, 90)},")
            append("\"completedKhatmahJuz\":${SimpleJson.intArray(payload.completedKhatmahJuz.distinct())},")
            append("\"favoriteSurahIds\":${SimpleJson.intArray(payload.favoriteSurahIds.distinct())},")
            append("\"favoriteAsmaIds\":${SimpleJson.intArray(payload.favoriteAsmaIds.distinct())},")
            append("\"bookmarkedAyahKeys\":${SimpleJson.stringArray(payload.bookmarkedAyahKeys.distinct())},")
            append("\"dhikrLifetimeCount\":${payload.dhikrLifetimeCount.coerceAtLeast(0)},")
            append("\"clientUpdatedAt\":${SimpleJson.quote(payload.clientUpdatedAt)}")
            append('}')
        }

        fun parseCloudSyncFetchResponse(raw: String): CloudSyncFetchResponse {
            val root = SimpleJson.parseObject(raw)
            val snapObj = root.optObj("snapshot")
            val updatedAt = root.optStringOrNull("updatedAt")
            if (snapObj == null) {
                return CloudSyncFetchResponse(snapshot = null, updatedAt = updatedAt)
            }
            fun readIntList(key: String): List<Int> = snapObj.optArr(key).mapNotNull {
                (it as? SimpleJsonValue.Num)?.value?.toInt()
            }
            fun readStringList(key: String): List<String> = snapObj.optArr(key).mapNotNull {
                (it as? SimpleJsonValue.Str)?.value?.takeIf { s -> s.isNotBlank() }
            }
            val payload = CloudSyncPayload(
                lastReadSurahId = snapObj.optInt("lastReadSurahId", 1).coerceIn(1, 114),
                lastReadAyahNumber = snapObj.optInt("lastReadAyahNumber", 1).coerceAtLeast(1),
                khatmahTargetDays = snapObj.optInt("khatmahTargetDays", 30).coerceIn(7, 90),
                completedKhatmahJuz = readIntList("completedKhatmahJuz"),
                favoriteSurahIds = readIntList("favoriteSurahIds"),
                favoriteAsmaIds = readIntList("favoriteAsmaIds"),
                bookmarkedAyahKeys = readStringList("bookmarkedAyahKeys"),
                dhikrLifetimeCount = snapObj.optInt("dhikrLifetimeCount", 0).coerceAtLeast(0),
                clientUpdatedAt = snapObj.optString("clientUpdatedAt")
            )
            return CloudSyncFetchResponse(snapshot = payload, updatedAt = updatedAt)
        }
    }
}
