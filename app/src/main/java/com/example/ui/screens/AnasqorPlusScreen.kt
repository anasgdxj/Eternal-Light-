package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.membership.MembershipEffectiveStatus
import com.example.membership.MembershipPlanInfo
import com.example.membership.MembershipUiState
import com.example.ui.components.EditorialSegmentedControl
import com.example.ui.components.GroupedHairlineDivider
import com.example.ui.components.GroupedSectionHeader
import com.example.ui.components.GroupedSettingsCard
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.tabularNumerals

@Composable
fun AnasqorPlusScreen(
    state: MembershipUiState,
    onNavigateBack: () -> Unit,
    onRefreshStatus: () -> Unit,
    onSignIn: (email: String, password: String) -> Unit,
    onSignUp: (email: String, password: String, displayName: String) -> Unit,
    onSendPasswordReset: (email: String) -> Unit,
    onSignOut: () -> Unit,
    onUploadCloudProgress: () -> Unit,
    onRestoreCloudProgress: () -> Unit,
    onRequestPlanCheckout: (planId: String) -> Unit,
    onClearFeedback: () -> Unit
) {
    BackHandler(onBack = onNavigateBack)

    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    var authTab by rememberSaveable { mutableIntStateOf(0) } // 0 = SignIn, 1 = SignUp
    var emailInput by rememberSaveable { mutableStateOf("") }
    var passwordInput by rememberSaveable { mutableStateOf("") }
    var displayNameInput by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onRefreshStatus()
    }

    val statusLabel = when (state.effectiveStatus) {
        MembershipEffectiveStatus.ACTIVE -> strings.plusStatusActiveBadge
        MembershipEffectiveStatus.EXPIRED -> strings.plusStatusExpiredBadge
        MembershipEffectiveStatus.REVOKED -> strings.plusStatusRevokedBadge
        MembershipEffectiveStatus.DISABLED -> strings.plusStatusDisabledBadge
        MembershipEffectiveStatus.FREE -> strings.plusStatusFreeBadge
    }

    val plansToDisplay = remember(state.plans) {
        if (state.plans.isNotEmpty()) state.plans else defaultFallbackPlans()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            // Top Editorial Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("plus_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        tint = noorColors.goldPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.plusBrandTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.textPrimary
                    )
                    Text(
                        text = if (isAr) {
                            "العبادات مجانية للجميع دائماً — ومزايا إضافية لدعم التطوير والمزامنة"
                        } else {
                            "Worship tools free forever — optional PLUS enhancements & cloud sync"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = noorColors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRefreshStatus,
                    enabled = !state.isLoading,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("plus_refresh_button")
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = noorColors.goldPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = strings.plusRefreshStatusButton,
                            tint = noorColors.goldPrimary
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Feedback Banner
                if (!state.feedbackMessage.isNullOrBlank()) {
                    item {
                        SanctuaryCard(
                            highlighted = !state.feedbackIsError,
                            cornerRadius = 16.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("plus_feedback_banner")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = state.feedbackMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (state.feedbackIsError) MaterialTheme.colorScheme.error else noorColors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onClearFeedback) {
                                    Text(strings.close, color = noorColors.goldPrimary)
                                }
                            }
                        }
                    }
                }

                // 1. Server-Verified Membership Status Card
                item {
                    SanctuaryCard(
                        highlighted = state.isPlusActive,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("plus_status_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = if (state.isPlusActive) noorColors.goldPrimary else noorColors.textSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    Text(
                                        text = if (isAr) state.planNameAr else state.planNameEn,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = noorColors.textPrimary
                                    )
                                    Text(
                                        text = if (state.isSignedIn) state.email else {
                                            if (isAr) "غير مسجّل — استخدم الحساب الموحد للمزامنة والتحقق" else "Not signed in — sign in to verify & sync"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = noorColors.textSecondary
                                    )
                                }
                            }
                            LuminousPillBadge(
                                text = statusLabel,
                                containerColor = if (state.isPlusActive) {
                                    noorColors.goldPrimary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (state.isPlusActive) noorColors.goldPrimary else noorColors.textSecondary
                            )
                        }

                        if (state.isSignedIn) {
                            Spacer(modifier = Modifier.height(10.dp))
                            GroupedHairlineDivider(insetStart = 0.dp)
                            Spacer(modifier = Modifier.height(10.dp))
                            val expiryText = when {
                                state.planId.equals("lifetime", ignoreCase = true) && state.isPlusActive ->
                                    if (isAr) "الصلاحية: دائمة (مدى الحياة)" else "Validity: Lifetime"
                                !state.expiresAt.isNullOrBlank() ->
                                    if (isAr) {
                                        val daysInfo = state.daysRemaining?.let { " • متبقٍ $it يوم" }.orEmpty()
                                        "تاريخ الانتهاء: ${state.expiresAt.take(10)}$daysInfo"
                                    } else {
                                        val daysInfo = state.daysRemaining?.let { " • $it days left" }.orEmpty()
                                        "Expires: ${state.expiresAt.take(10)}$daysInfo"
                                    }
                                else ->
                                    if (isAr) "الخطة الحالية: مجانية • المصدر: ${state.source}" else "Plan: Free • Source: ${state.source}"
                            }
                            Text(
                                text = expiryText,
                                style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                                color = noorColors.textSecondary
                            )
                        }
                    }
                }

                // 2. Unified Account Card (Sign In / Create Account or Account Summary)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupedSectionHeader(title = strings.plusAuthSectionTitle)
                        GroupedSettingsCard {
                            if (!state.isSignedIn) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    EditorialSegmentedControl(
                                        options = listOf(strings.plusAuthSignInTab, strings.plusAuthSignUpTab),
                                        selectedIndex = authTab,
                                        onSelect = { authTab = it },
                                        testTagPrefix = "plus_auth_tab"
                                    )
                                    if (authTab == 1) {
                                        OutlinedTextField(
                                            value = displayNameInput,
                                            onValueChange = { displayNameInput = it },
                                            label = { Text(strings.plusAuthNameLabel) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("plus_name_input")
                                        )
                                    }
                                    OutlinedTextField(
                                        value = emailInput,
                                        onValueChange = { emailInput = it },
                                        label = { Text(strings.plusAuthEmailLabel) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = ImeAction.Next
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("plus_email_input")
                                    )
                                    OutlinedTextField(
                                        value = passwordInput,
                                        onValueChange = { passwordInput = it },
                                        label = { Text(strings.plusAuthPasswordLabel) },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("plus_password_input")
                                    )

                                    Button(
                                        onClick = {
                                            if (authTab == 0) {
                                                onSignIn(emailInput, passwordInput)
                                            } else {
                                                onSignUp(emailInput, passwordInput, displayNameInput)
                                            }
                                        },
                                        enabled = !state.isLoading && emailInput.isNotBlank() && passwordInput.length >= 6,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = noorColors.goldPrimary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("plus_auth_submit_button")
                                    ) {
                                        Text(
                                            text = if (authTab == 0) strings.plusAuthSignInButton else strings.plusAuthSignUpButton,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    if (authTab == 0) {
                                        TextButton(
                                            onClick = { onSendPasswordReset(emailInput) },
                                            enabled = !state.isLoading && emailInput.isNotBlank(),
                                            modifier = Modifier
                                                .align(Alignment.End)
                                                .testTag("plus_forgot_password_button")
                                        ) {
                                            Text(strings.plusAuthForgotPasswordButton, color = noorColors.goldPrimary)
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            tint = noorColors.goldPrimary
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = state.email,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = noorColors.textPrimary
                                            )
                                            Text(
                                                text = "UID: ${state.uid}",
                                                style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                                color = noorColors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = onSignOut,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(0.75.dp, noorColors.glassBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("plus_sign_out_button")
                                    ) {
                                        Text(strings.plusAuthSignOutButton, color = noorColors.textPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Cloud Sync (PLUS Server-Enforced)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupedSectionHeader(title = strings.plusCloudSyncTitle)
                        GroupedSettingsCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (state.isPlusActive) Icons.Rounded.CloudDone else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (state.isPlusActive) noorColors.goldPrimary else noorColors.textSecondary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.plusCloudSyncSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = noorColors.textSecondary
                                        )
                                        state.lastCloudSyncAt?.let { synced ->
                                            Text(
                                                text = if (isAr) "آخر مزامنة: ${synced.take(16)}" else "Last sync: ${synced.take(16)}",
                                                style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                                color = noorColors.goldPrimary
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onUploadCloudProgress,
                                        enabled = state.isSignedIn && state.isPlusActive && !state.isSyncingCloud,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = noorColors.goldPrimary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("plus_upload_sync_button")
                                    ) {
                                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.plusUploadSyncButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = onRestoreCloudProgress,
                                        enabled = state.isSignedIn && state.isPlusActive && !state.isSyncingCloud,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(0.75.dp, noorColors.glassBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("plus_restore_sync_button")
                                    ) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.plusRestoreSyncButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Core Worship Guarantee + Comparison
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupedSectionHeader(title = strings.plusFreeGuaranteeTitle)
                        GroupedSettingsCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.plusFreeGuaranteeBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = noorColors.textSecondary
                                )
                                GroupedHairlineDivider(insetStart = 0.dp)
                                PlusPerkRow(
                                    title = if (isAr) "المزامنة السحابية الموثقة بين الويب والأندرويد" else "Cloud sync across Website & Android",
                                    isIncluded = state.isPlusActive
                                )
                                PlusPerkRow(
                                    title = if (isAr) "جميع الخطوط الإضافية وأيقونات التطبيق الفاخرة" else "Additional UI typefaces & premium app icons",
                                    isIncluded = state.isPlusActive
                                )
                                PlusPerkRow(
                                    title = if (isAr) "٣٠ نمطاً للجزيرة العائمة (بدلاً من ٨ أنماط مجانية)" else "All 30 Floating Dhikr Overlay styles (8 free)",
                                    isIncluded = state.isPlusActive
                                )
                                PlusPerkRow(
                                    title = if (isAr) "تنبيهات يومية مخصصة حتى ١٠٠ تنبيه (بدلاً من ٢)" else "Up to 100 custom daily reminders (2 free)",
                                    isIncluded = state.isPlusActive
                                )
                            }
                        }
                    }
                }

                // 5. Dynamic Plans + Honest Disabled Payment Gateway Readiness
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GroupedSectionHeader(title = strings.plusPlansTitle)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = noorColors.goldPrimary.copy(alpha = 0.09f),
                            border = BorderStroke(0.75.dp, noorColors.goldPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.paymentGateway.notice,
                                style = MaterialTheme.typography.bodySmall,
                                color = noorColors.textPrimary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }

                        plansToDisplay.filter { it.id != "free" }.forEach { plan ->
                            val isCurrent = state.isPlusActive && state.planId.equals(plan.id, ignoreCase = true)
                            SanctuaryCard(
                                highlighted = plan.id == "yearly" || isCurrent,
                                cornerRadius = 16.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("plus_plan_card_${plan.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isAr) plan.nameAr else plan.nameEn,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = noorColors.textPrimary
                                        )
                                        val durationText = when {
                                            plan.durationDays == null -> if (isAr) "مدى الحياة" else "Lifetime access"
                                            else -> if (isAr) "كل ${plan.durationDays} يوماً" else "Every ${plan.durationDays} days"
                                        }
                                        Text(
                                            text = durationText,
                                            style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                                            color = noorColors.textSecondary
                                        )
                                    }
                                    plan.badgeText?.takeIf { it.isNotBlank() }?.let { badge ->
                                        LuminousPillBadge(text = badge, icon = Icons.Rounded.AutoAwesome)
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                val priceStr = "$${plan.priceCents / 100}.${(plan.priceCents % 100).toString().padStart(2, '0')} ${plan.currency}"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = priceStr,
                                        style = MaterialTheme.typography.titleLarge.tabularNumerals(),
                                        fontWeight = FontWeight.Bold,
                                        color = noorColors.goldPrimary
                                    )
                                    Button(
                                        onClick = { onRequestPlanCheckout(plan.id) },
                                        enabled = !isCurrent && !state.isLoading,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = noorColors.goldPrimary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("plus_checkout_button_${plan.id}")
                                    ) {
                                        Text(
                                            text = when {
                                                isCurrent -> if (isAr) "مفعّلة الآن" else "Active"
                                                !state.paymentGateway.enabled -> if (isAr) "الدفع غير مفعّل" else "Payment Disabled"
                                                else -> strings.plusUpgradeNowCta
                                            },
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .height(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlusPerkRow(
    title: String,
    isIncluded: Boolean
) {
    val noorColors = LocalNoorColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (isIncluded) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
            contentDescription = null,
            tint = if (isIncluded) noorColors.goldPrimary else noorColors.textSecondary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = if (isIncluded) noorColors.textPrimary else noorColors.textSecondary
        )
    }
}

private fun defaultFallbackPlans(): List<MembershipPlanInfo> = listOf(
    MembershipPlanInfo(
        id = "monthly",
        nameAr = "نُور الأَبَد بلس الشهري",
        nameEn = "Noor Al-Abad Plus Monthly",
        priceCents = 299,
        currency = "USD",
        durationDays = 30,
        badgeText = "مرونة شهرية",
        features = emptyList()
    ),
    MembershipPlanInfo(
        id = "yearly",
        nameAr = "نُور الأَبَد بلس السنوي",
        nameEn = "Noor Al-Abad Plus Yearly",
        priceCents = 1999,
        currency = "USD",
        durationDays = 365,
        badgeText = "الأفضل قيمة",
        features = emptyList()
    ),
    MembershipPlanInfo(
        id = "lifetime",
        nameAr = "نُور الأَبَد بلس الدائم",
        nameEn = "Noor Al-Abad Plus Lifetime",
        priceCents = 4999,
        currency = "USD",
        durationDays = null,
        badgeText = "دفعة واحدة",
        features = emptyList()
    )
)
