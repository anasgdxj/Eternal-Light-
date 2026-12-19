package com.example.blurshield.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.LocalNoorColors

@Composable
fun PermissionDisclosureScreen(
    viewModel: BlurShieldViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val noorColors = LocalNoorColors.current

    BackHandler(onBack = onNavigateBack)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPermissions()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    fun openOverlayPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        runCatching { overlayPermissionLauncher.launch(intent) }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp),
                contentPadding = PaddingValues(top = 10.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = noorColors.glassSurface,
                            border = BorderStroke(0.8.dp, noorColors.glassBorder)
                        ) {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("blur_disclosure_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "رجوع",
                                    tint = noorColors.goldPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "شفافية الصلاحيات والخصوصية",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.textPrimary
                            )
                            Text(
                                text = "إفصاح واضح قبل منح أي إذن للنظام",
                                style = MaterialTheme.typography.bodySmall,
                                color = noorColors.textSecondary
                            )
                        }
                    }
                }

                // On-Device Privacy Guarantee Hero Card
                item {
                    SanctuaryCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = noorColors.emeraldAccent,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = "تعهد الخصوصية الكاملة (On-Device ١٠٠٪)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "• يتم تحليل إطارات الشاشة في الذاكرة العشوائية (RAM) على جهازك فقط ثم التخلص منها فوراً.\n" +
                                "• لا يتم حفظ أو تسجيل أي لقطة شاشة أو مقطع فيديو في ذاكرة الهاتف.\n" +
                                "• لا يتم إرسال أو رفع أي صورة أو بيانات إلى أي خادم أو طرف ثالث عبر الإنترنت.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = noorColors.textSecondary
                        )
                    }
                }

                // 1. Overlay Permission Disclosure
                item {
                    PermissionItemCard(
                        icon = Icons.Rounded.Layers,
                        title = "١. الظهور فوق التطبيقات الأخرى (SYSTEM_ALERT_WINDOW)",
                        explanation = "نحتاج هذا الإذن فقط لرسم طبقة التغبيش والحجب الهادئة فوق الفيديوهات والمشاهد المرصودة أثناء تصفحك للتطبيقات المختارة، ولإظهار زر «المعاينة المؤقتة».",
                        isGranted = uiState.hasOverlayPermission,
                        actionLabel = if (uiState.hasOverlayPermission) "مفعّل بنجاح" else "تفعيل الظهور فوق التطبيقات",
                        onActionClick = ::openOverlayPermissionSettings
                    )
                }

                // 2. MediaProjection Disclosure
                item {
                    PermissionItemCard(
                        icon = Icons.Rounded.CastConnected,
                        title = "٢. القراءة اللحظية للشاشة (MediaProjection)",
                        explanation = "يُستخدم لقراءة إطارات الشاشة لحظياً على الجهاز بغرض رصد مناطق الوجوه/الأشخاص. يطلب أندرويد موافقتك الصريحة في كل جلسة تشغيل، ويمكنك إيقافها بضغطة واحدة من الإشعار أو شريط الحالة.",
                        isGranted = uiState.isShieldActive,
                        actionLabel = if (uiState.isShieldActive) "جلسة الحماية نشطة الآن" else "يُطلب تلقائياً عند تشغيل الدرع",
                        onActionClick = onNavigateBack
                    )
                }

                // 3. Notifications (Foreground Service)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    item {
                        PermissionItemCard(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "٣. إشعار الخدمة المستمرة (POST_NOTIFICATIONS)",
                            explanation = "يلزم أندرويد عرض إشعار واضح ومستمر طوال عمل الخدمة الخلفية لضمان علمك بعمل الدرع وإتاحة زر الإيقاف الفوري.",
                            isGranted = uiState.hasNotificationPermission,
                            actionLabel = if (uiState.hasNotificationPermission) "الإشعارات مفعّلة" else "منح إذن الإشعارات",
                            onActionClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        )
                    }
                }

                item {
                    Button(
                        onClick = onNavigateBack,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = noorColors.emeraldAccent,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("blur_disclosure_continue_button")
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("فهمت ذلك • العودة لدرع التغبيش", fontWeight = FontWeight.Bold)
                    }
                }

                item {
                    Spacer(modifier = Modifier.navigationBarsPadding().height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun PermissionItemCard(
    icon: ImageVector,
    title: String,
    explanation: String,
    isGranted: Boolean,
    actionLabel: String,
    onActionClick: () -> Unit
) {
    val noorColors = LocalNoorColors.current

    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = noorColors.goldPrimary, modifier = Modifier.size(22.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.textPrimary
                )
            }
            if (isGranted) {
                LuminousPillBadge(
                    text = "ممنوح",
                    icon = Icons.Rounded.CheckCircle,
                    containerColor = noorColors.emeraldAccent.copy(alpha = 0.14f),
                    contentColor = noorColors.emeraldAccent
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = explanation,
            style = MaterialTheme.typography.bodySmall,
            color = noorColors.textSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onActionClick,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(0.8.dp, if (isGranted) noorColors.emeraldAccent else noorColors.goldPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
        ) {
            Text(
                text = actionLabel,
                color = if (isGranted) noorColors.emeraldAccent else noorColors.goldPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
