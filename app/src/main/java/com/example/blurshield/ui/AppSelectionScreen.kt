package com.example.blurshield.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.blurshield.model.AppFilterMode
import com.example.blurshield.model.InstalledAppItem
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.LocalNoorColors

@Composable
fun AppSelectionScreen(
    viewModel: BlurShieldViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val noorColors = LocalNoorColors.current
    var sensitiveConfirmTarget by remember { mutableStateOf<InstalledAppItem?>(null) }

    BackHandler(onBack = onNavigateBack)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                // Header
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
                                .testTag("blur_apps_back_button")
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
                            text = "التطبيقات المشمولة بالحماية",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.textPrimary
                        )
                        Text(
                            text = "اختر التطبيقات التي يعمل فوقها الدرع مثل YouTube وTikTok لتوفير البطارية",
                            style = MaterialTheme.typography.bodySmall,
                            color = noorColors.textSecondary
                        )
                    }
                    LuminousPillBadge(
                        text = "${uiState.selectedInstalledCount} / ${uiState.installedApps.size}",
                        containerColor = noorColors.emeraldAccent.copy(alpha = 0.14f),
                        contentColor = noorColors.emeraldAccent
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search bar with clear action
                OutlinedTextField(
                    value = uiState.appSearchQuery,
                    onValueChange = viewModel::updateAppSearchQuery,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = noorColors.goldPrimary
                        )
                    },
                    trailingIcon = {
                        if (uiState.appSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.updateAppSearchQuery("") },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("blur_apps_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "مسح البحث",
                                    tint = noorColors.textSecondary
                                )
                            }
                        }
                    },
                    placeholder = { Text("ابحث باسم التطبيق أو الحزمة…") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("blur_apps_search_field")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Filter chips row
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AppFilterMode.entries) { filter ->
                        val isSelected = uiState.appFilterMode == filter
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.setAppFilterMode(filter) },
                            label = {
                                Text(
                                    text = filter.titleArabic,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.emeraldAccent.copy(alpha = 0.18f),
                                selectedLabelColor = noorColors.emeraldAccent,
                                containerColor = noorColors.glassSurface,
                                labelColor = noorColors.textSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = noorColors.glassBorder,
                                selectedBorderColor = noorColors.emeraldAccent
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("blur_apps_filter_${filter.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Compact quick-action bar
                SanctuaryCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "حماية انتقائية موفرة للطاقة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.textPrimary
                            )
                            Text(
                                text = "المحددة حالياً: ${uiState.settings.includedPackages.size} حزمة",
                                style = MaterialTheme.typography.labelSmall,
                                color = noorColors.textSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = viewModel::selectRecommendedVideoAppsOnly,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.8.dp, noorColors.emeraldAccent.copy(alpha = 0.65f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("blur_apps_preset_recommended")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VideoLibrary,
                                    contentDescription = null,
                                    tint = noorColors.emeraldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "الموصى بها",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = noorColors.emeraldAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = viewModel::clearAllIncludedPackages,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.8.dp, noorColors.glassBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("blur_apps_clear_all")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = "إلغاء تحديد الكل",
                                    tint = noorColors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Main content list / loading / empty state
                when {
                    uiState.isLoadingApps -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = noorColors.goldPrimary)
                                Text(
                                    text = "جارٍ فحص التطبيقات المثبتة محلياً…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = noorColors.textSecondary
                                )
                            }
                        }
                    }

                    uiState.filteredApps.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterListOff,
                                    contentDescription = null,
                                    tint = noorColors.goldPrimary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "لا توجد تطبيقات مطابقة للبحث أو التصنيف الحالي",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = noorColors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(
                                    onClick = {
                                        viewModel.updateAppSearchQuery("")
                                        viewModel.setAppFilterMode(AppFilterMode.ALL)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("إعادة عرض كل التطبيقات")
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = uiState.filteredApps,
                                key = { it.packageName }
                            ) { app ->
                                val isIncluded = uiState.settings.includedPackages.contains(app.packageName)
                                InstalledAppSelectionRow(
                                    app = app,
                                    isIncluded = isIncluded,
                                    loadIcon = { viewModel.loadAppIcon(app.packageName) },
                                    onToggle = {
                                        if (!isIncluded && app.isExcludedSensitiveApp) {
                                            sensitiveConfirmTarget = app
                                        } else {
                                            viewModel.toggleIncludedPackage(app.packageName)
                                        }
                                    }
                                )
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
        }

        sensitiveConfirmTarget?.let { targetApp ->
            AlertDialog(
                onDismissRequest = { sensitiveConfirmTarget = null },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = noorColors.goldPrimary
                    )
                },
                title = {
                    Text(
                        text = "تطبيق حساس مستبعد افتراضياً",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "تفعيل الدرع فوق «${targetApp.appName}» قد يغطي الكاميرا أو الصور أو الإعدادات عن طريق الخطأ. هل ترغب بتفعيله رغم ذلك؟",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.toggleIncludedPackage(targetApp.packageName)
                            sensitiveConfirmTarget = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = noorColors.emeraldAccent,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Text("تفعيل على أي حال", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { sensitiveConfirmTarget = null }) {
                        Text("إبقاء مستبعداً")
                    }
                }
            )
        }
    }
}

@Composable
private fun InstalledAppSelectionRow(
    app: InstalledAppItem,
    isIncluded: Boolean,
    loadIcon: suspend () -> Bitmap?,
    onToggle: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    var appIconBitmap by remember(app.packageName) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(app.packageName) {
        appIconBitmap = loadIcon()
    }

    val containerColor by animateColorAsState(
        targetValue = if (isIncluded) {
            noorColors.emeraldAccent.copy(alpha = 0.11f)
        } else {
            noorColors.glassSurface
        },
        animationSpec = tween(180),
        label = "app_row_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isIncluded) {
            noorColors.emeraldAccent.copy(alpha = 0.58f)
        } else {
            noorColors.glassBorder
        },
        animationSpec = tween(180),
        label = "app_row_border"
    )

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(0.9.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("blur_app_row_${app.packageName}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = (if (isIncluded) noorColors.emeraldAccent else noorColors.goldPrimary).copy(alpha = 0.14f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val bmp = appIconBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = app.appName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Icon(
                            imageVector = if (isIncluded) Icons.Rounded.Shield else Icons.Rounded.Apps,
                            contentDescription = app.appName,
                            tint = if (isIncluded) noorColors.emeraldAccent else noorColors.goldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isRecommendedTarget) {
                        LuminousPillBadge(
                            text = "موصى به",
                            containerColor = noorColors.emeraldAccent.copy(alpha = 0.16f),
                            contentColor = noorColors.emeraldAccent
                        )
                    } else if (app.isExcludedSensitiveApp) {
                        LuminousPillBadge(
                            text = "حساس",
                            containerColor = noorColors.goldPrimary.copy(alpha = 0.16f),
                            contentColor = noorColors.goldPrimary
                        )
                    }
                }
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = noorColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Switch(
                checked = isIncluded,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                    checkedTrackColor = noorColors.emeraldAccent
                )
            )
        }
    }
}
