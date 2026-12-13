package com.example.membership

import android.content.Context
import com.example.data.local.PreferencesManager
import com.example.data.local.UserPreferencesState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

class MembershipRepository(
    context: Context,
    private val prefsManager: PreferencesManager
) {
    private val authClient = AnasqorAccountAuthClient(context.applicationContext)
    private val apiClient = AnasqorPlusApiClient()

    private val _uiState = MutableStateFlow(MembershipUiState())
    val uiState: StateFlow<MembershipUiState> = _uiState.asStateFlow()

    suspend fun initializeAndSync(isArabic: Boolean = true) {
        val cached = prefsManager.membershipCacheFlow.first()
        val signedIn = authClient.isSignedIn()
        val uid = authClient.currentUid()
        val email = authClient.currentEmail()

        // Apply strict bounded offline cache only for the matching signed-in UID.
        val cachedValidPlus = signedIn && cached.uid == uid && MembershipCachePolicy.resolveCachedIsPlus(cached)
        _uiState.update { current ->
            current.copy(
                isSignedIn = signedIn,
                uid = uid,
                email = email.ifBlank { cached.email },
                isPlusActive = cachedValidPlus,
                planId = if (cachedValidPlus) cached.planId else "free",
                planNameAr = if (cachedValidPlus) cached.planNameAr else "العضوية المجانية",
                planNameEn = if (cachedValidPlus) cached.planNameEn else "Noor Al-Abad Free",
                effectiveStatus = if (cachedValidPlus) MembershipEffectiveStatus.ACTIVE else MembershipEffectiveStatus.FREE,
                expiresAt = cached.expiresAt,
                source = if (cachedValidPlus) "verified_cache" else "local",
                entitlements = if (cachedValidPlus) MembershipEntitlements.PLUS_DEFAULT else MembershipEntitlements.FREE_DEFAULT,
                lastVerifiedMs = cached.lastVerifiedMs
            )
        }

        refreshPlans()
        if (signedIn) {
            refreshMembershipFromServer(isArabic = isArabic)
        }
    }

    suspend fun refreshPlans() {
        when (val outcome = apiClient.fetchPlans()) {
            is ApiOutcome.Success -> {
                _uiState.update {
                    it.copy(
                        plans = outcome.data.plans,
                        paymentGateway = outcome.data.paymentGateway
                    )
                }
            }
            is ApiOutcome.HttpError, is ApiOutcome.NetworkError -> Unit
        }
    }

    suspend fun refreshMembershipFromServer(isArabic: Boolean = true) {
        if (!authClient.isSignedIn()) {
            _uiState.update {
                it.copy(
                    isSignedIn = false,
                    isPlusActive = false,
                    planId = "free",
                    effectiveStatus = MembershipEffectiveStatus.FREE,
                    entitlements = MembershipEntitlements.FREE_DEFAULT
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true) }
        val token = runCatching { authClient.getFreshIdToken(true) }.getOrNull()
        if (token.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    feedbackMessage = if (isArabic) "تعذر التحقق من جلسة الحساب حالياً." else "Could not verify account session.",
                    feedbackIsError = true
                )
            }
            return
        }

        when (val outcome = apiClient.fetchMembershipMe(token)) {
            is ApiOutcome.Success -> {
                val snap = outcome.data.snapshot
                val now = System.currentTimeMillis()
                prefsManager.saveMembershipCache(
                    CachedMembershipRecord(
                        uid = snap.uid,
                        email = snap.email,
                        planId = snap.planId,
                        planNameAr = snap.planNameAr,
                        planNameEn = snap.planNameEn,
                        status = snap.effectiveStatus.id,
                        expiresAt = snap.expiresAt,
                        lastVerifiedMs = now
                    )
                )
                _uiState.update {
                    it.copy(
                        isSignedIn = true,
                        uid = snap.uid,
                        email = snap.email,
                        isLoading = false,
                        isPlusActive = snap.isPlus,
                        planId = snap.planId,
                        planNameAr = snap.planNameAr,
                        planNameEn = snap.planNameEn,
                        effectiveStatus = snap.effectiveStatus,
                        expiresAt = snap.expiresAt,
                        daysRemaining = snap.daysRemaining,
                        source = snap.source,
                        entitlements = snap.entitlements,
                        paymentGateway = outcome.data.paymentGateway,
                        lastVerifiedMs = now
                    )
                }
            }
            is ApiOutcome.HttpError -> {
                if (outcome.code == "ACCOUNT_DISABLED") {
                    prefsManager.clearMembershipCache()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isPlusActive = false,
                            planId = "free",
                            effectiveStatus = MembershipEffectiveStatus.DISABLED,
                            entitlements = MembershipEntitlements.FREE_DEFAULT,
                            feedbackMessage = outcome.message,
                            feedbackIsError = true
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            feedbackMessage = outcome.message,
                            feedbackIsError = true
                        )
                    }
                }
            }
            is ApiOutcome.NetworkError -> {
                // Keep valid cached status within 72h grace; never elevate without server confirmation.
                val cached = prefsManager.membershipCacheFlow.first()
                val uid = authClient.currentUid()
                val valid = cached.uid == uid && MembershipCachePolicy.resolveCachedIsPlus(cached)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isPlusActive = valid,
                        entitlements = if (valid) MembershipEntitlements.PLUS_DEFAULT else MembershipEntitlements.FREE_DEFAULT,
                        effectiveStatus = if (valid) MembershipEffectiveStatus.ACTIVE else MembershipEffectiveStatus.FREE,
                        feedbackMessage = if (isArabic) {
                            "تعذر الاتصال بالخادم؛ يتم عرض آخر حالة موثقة."
                        } else {
                            "Offline; showing last verified membership status."
                        },
                        feedbackIsError = false
                    )
                }
            }
        }
    }

    suspend fun signIn(email: String, password: String, isArabic: Boolean) {
        _uiState.update { it.copy(isLoading = true, feedbackMessage = null) }
        val result = authClient.signIn(email, password)
        if (result.isFailure) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    feedbackMessage = friendlyAuthError(result.exceptionOrNull(), isArabic),
                    feedbackIsError = true
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                isSignedIn = true,
                uid = authClient.currentUid(),
                email = authClient.currentEmail(),
                feedbackMessage = if (isArabic) "تم تسجيل الدخول بنجاح." else "Signed in successfully.",
                feedbackIsError = false
            )
        }
        refreshMembershipFromServer(isArabic)
    }

    suspend fun signUp(email: String, password: String, displayName: String, isArabic: Boolean) {
        _uiState.update { it.copy(isLoading = true, feedbackMessage = null) }
        val result = authClient.signUp(email, password, displayName)
        if (result.isFailure) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    feedbackMessage = friendlyAuthError(result.exceptionOrNull(), isArabic),
                    feedbackIsError = true
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                isSignedIn = true,
                uid = authClient.currentUid(),
                email = authClient.currentEmail(),
                feedbackMessage = if (isArabic) "تم إنشاء حسابك بنجاح. استخدم البريد وكلمة المرور نفسيهما على الموقع." else "Account created. Use the same email and password on the website.",
                feedbackIsError = false
            )
        }
        refreshMembershipFromServer(isArabic)
    }

    suspend fun sendPasswordReset(email: String, isArabic: Boolean) {
        _uiState.update { it.copy(isLoading = true, feedbackMessage = null) }
        val result = authClient.sendPasswordReset(email)
        _uiState.update {
            if (result.isSuccess) {
                it.copy(
                    isLoading = false,
                    feedbackMessage = if (isArabic) {
                        "تم إرسال رابط استعادة كلمة المرور إلى بريدك."
                    } else {
                        "Password reset email sent."
                    },
                    feedbackIsError = false
                )
            } else {
                it.copy(
                    isLoading = false,
                    feedbackMessage = friendlyAuthError(result.exceptionOrNull(), isArabic),
                    feedbackIsError = true
                )
            }
        }
    }

    suspend fun signOut() {
        authClient.signOut()
        prefsManager.clearMembershipCache()
        _uiState.update { current ->
            MembershipUiState(
                plans = current.plans,
                paymentGateway = current.paymentGateway
            )
        }
    }

    suspend fun uploadCloudProgress(prefs: UserPreferencesState, isArabic: Boolean) {
        if (!authClient.isSignedIn()) return
        _uiState.update { it.copy(isSyncingCloud = true, feedbackMessage = null) }
        val token = runCatching { authClient.getFreshIdToken(true) }.getOrNull()
        if (token.isNullOrBlank()) {
            _uiState.update { it.copy(isSyncingCloud = false) }
            return
        }
        val payload = CloudSyncPayload(
            lastReadSurahId = prefs.lastReadSurahId,
            lastReadAyahNumber = prefs.lastReadAyahNumber,
            khatmahTargetDays = prefs.khatmahTargetDays,
            completedKhatmahJuz = prefs.completedKhatmahJuz.toList().sorted(),
            favoriteSurahIds = prefs.favoriteSurahIds.toList().sorted(),
            favoriteAsmaIds = prefs.favoriteAsmaIds.toList().sorted(),
            bookmarkedAyahKeys = prefs.bookmarkedAyahKeys.toList().sorted(),
            dhikrLifetimeCount = prefs.dhikrLifetimeCount,
            clientUpdatedAt = MembershipCachePolicy.formatIsoUtc(System.currentTimeMillis())
        )
        when (val outcome = apiClient.pushCloudSync(token, payload)) {
            is ApiOutcome.Success -> {
                _uiState.update {
                    it.copy(
                        isSyncingCloud = false,
                        lastCloudSyncAt = outcome.data ?: payload.clientUpdatedAt,
                        feedbackMessage = if (isArabic) {
                            "تم حفظ تقدمك في السحابة بنجاح."
                        } else {
                            "Progress synced to cloud."
                        },
                        feedbackIsError = false
                    )
                }
            }
            is ApiOutcome.HttpError -> {
                if (outcome.code == "PLUS_REQUIRED") {
                    refreshMembershipFromServer(isArabic)
                }
                _uiState.update {
                    it.copy(
                        isSyncingCloud = false,
                        feedbackMessage = outcome.message,
                        feedbackIsError = true
                    )
                }
            }
            is ApiOutcome.NetworkError -> {
                _uiState.update {
                    it.copy(
                        isSyncingCloud = false,
                        feedbackMessage = if (isArabic) "تعذّر الاتصال بالخادم للمزامنة." else outcome.message,
                        feedbackIsError = true
                    )
                }
            }
        }
    }

    suspend fun restoreCloudProgress(isArabic: Boolean): CloudSyncPayload? {
        if (!authClient.isSignedIn()) return null
        _uiState.update { it.copy(isSyncingCloud = true, feedbackMessage = null) }
        val token = runCatching { authClient.getFreshIdToken(true) }.getOrNull()
        if (token.isNullOrBlank()) {
            _uiState.update { it.copy(isSyncingCloud = false) }
            return null
        }
        return when (val outcome = apiClient.fetchCloudSync(token)) {
            is ApiOutcome.Success -> {
                val snap = outcome.data.snapshot
                _uiState.update {
                    it.copy(
                        isSyncingCloud = false,
                        lastCloudSyncAt = outcome.data.updatedAt,
                        feedbackMessage = if (snap != null) {
                            if (isArabic) "تمت استعادة النسخة السحابية بنجاح." else "Cloud progress restored."
                        } else {
                            if (isArabic) "لا توجد نسخة سحابية محفوظة بعد." else "No cloud snapshot found yet."
                        },
                        feedbackIsError = false
                    )
                }
                snap
            }
            is ApiOutcome.HttpError -> {
                if (outcome.code == "PLUS_REQUIRED") {
                    refreshMembershipFromServer(isArabic)
                }
                _uiState.update {
                    it.copy(
                        isSyncingCloud = false,
                        feedbackMessage = outcome.message,
                        feedbackIsError = true
                    )
                }
                null
            }
            is ApiOutcome.NetworkError -> {
                _uiState.update {
                    it.copy(
                        isSyncingCloud = false,
                        feedbackMessage = if (isArabic) "تعذّر الاتصال بالخادم." else outcome.message,
                        feedbackIsError = true
                    )
                }
                null
            }
        }
    }

    suspend fun requestPlanCheckout(planId: String, isArabic: Boolean) {
        if (!authClient.isSignedIn()) {
            _uiState.update {
                it.copy(
                    feedbackMessage = if (isArabic) "سجّل الدخول بحسابك أولاً." else "Please sign in first.",
                    feedbackIsError = false
                )
            }
            return
        }
        val token = runCatching { authClient.getFreshIdToken(true) }.getOrNull() ?: return
        when (val outcome = apiClient.requestPaymentCheckout(token, planId)) {
            is ApiOutcome.Success -> {
                _uiState.update {
                    it.copy(
                        paymentGateway = outcome.data,
                        feedbackMessage = outcome.data.notice,
                        feedbackIsError = false
                    )
                }
            }
            is ApiOutcome.HttpError -> {
                _uiState.update {
                    it.copy(
                        feedbackMessage = outcome.message,
                        feedbackIsError = outcome.statusCode != 503
                    )
                }
            }
            is ApiOutcome.NetworkError -> {
                _uiState.update {
                    it.copy(
                        feedbackMessage = if (isArabic) "تعذّر الاتصال ببوابة الدفع." else outcome.message,
                        feedbackIsError = true
                    )
                }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null, feedbackIsError = false) }
    }

    private fun friendlyAuthError(err: Throwable?, isArabic: Boolean): String {
        val code = (err as? com.google.firebase.auth.FirebaseAuthException)?.errorCode.orEmpty()
        val message = when (code) {
            "ERROR_INVALID_EMAIL" ->
                if (isArabic) "أدخل بريداً إلكترونياً صحيحاً." else "Enter a valid email address."
            "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND" ->
                if (isArabic) "البريد الإلكتروني أو كلمة المرور غير صحيحة." else "Invalid email or password."
            "ERROR_EMAIL_ALREADY_IN_USE" ->
                if (isArabic) "هذا البريد مسجّل بالفعل. استخدم تسجيل الدخول." else "This email is already registered. Sign in instead."
            "ERROR_WEAK_PASSWORD" ->
                if (isArabic) "يجب ألا تقل كلمة المرور عن 6 أحرف." else "Password must be at least 6 characters."
            "ERROR_USER_DISABLED" ->
                if (isArabic) "تم إيقاف هذا الحساب. تواصل مع الدعم." else "This account has been disabled. Contact support."
            "ERROR_TOO_MANY_REQUESTS" ->
                if (isArabic) "محاولات كثيرة. حاول مرة أخرى لاحقاً." else "Too many attempts. Try again later."
            "ERROR_NETWORK_REQUEST_FAILED" ->
                if (isArabic) "تعذر الاتصال. تحقق من الإنترنت وحاول مجدداً." else "Connection failed. Check your internet and retry."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                if (isArabic) "طريقة تسجيل الدخول هذه غير مفعّلة حالياً." else "This sign-in method is not enabled."
            else -> if (isArabic) {
                "تعذر إتمام تسجيل الدخول. تحقق من البيانات وحاول مجدداً."
            } else {
                "Could not complete sign-in. Check your details and try again."
            }
        }
        return message
    }
}
