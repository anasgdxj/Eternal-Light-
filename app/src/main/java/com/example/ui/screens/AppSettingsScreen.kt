package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.core.content.FileProvider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.update.AppUpdateChecker
import com.example.data.update.UpdateCheckResult
import com.example.ui.theme.NoorUiFont
import com.example.ui.theme.resolveNoorUiFontFamily
import kotlinx.coroutines.launch
import java.io.File

private const val NOOR_WEBSITE_URL = "https://noor-alabad.pages.dev/"
private const val NOOR_DOWNLOAD_URL = "https://noor-alabad.pages.dev/downloads/app-release.apk"
private const val DEVELOPER_INSTAGRAM_URL = "https://www.instagram.com/anasgdxj/"
private const val DEVELOPER_YOUTUBE_URL = "https://www.youtube.com/@anasgdxj"
private const val DEVELOPER_TELEGRAM_URL = "https://t.me/Lightforever0"

@Composable
fun AppSettingsScreen(
    selectedFontId: String,
    onSelectFont: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var updateCheckResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var downloadedUpdateFile by remember { mutableStateOf<File?>(null) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var updateDownloadFailed by remember { mutableStateOf(false) }
    var requiresInstallPermission by remember { mutableStateOf(false) }
    var installLaunchFailed by remember { mutableStateOf(false) }
    BackHandler(onBack = onNavigateBack)

    fun checkForUpdates() {
        if (isCheckingUpdate) return
        downloadedUpdateFile = null
        updateDownloadFailed = false
        installLaunchFailed = false
        coroutineScope.launch {
            isCheckingUpdate = true
            updateCheckResult = AppUpdateChecker.check(
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE
            )
            isCheckingUpdate = false
        }
    }

    LaunchedEffect(Unit) {
        checkForUpdates()
    }

    fun openExternalUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    fun installDownloadedUpdate(apkFile: File) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                requiresInstallPermission = true
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    )
                )
                return
            }

            requiresInstallPermission = false
            val apkUri = FileProvider.getUriForFile(
                context,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
            installLaunchFailed = false
        } catch (_: Exception) {
            installLaunchFailed = true
        }
    }

    fun shareApplication() {
        val shareText = buildString {
            appendLine("نُور الأَبَد — رفيق القرآن الكريم والأذكار ومواقيت الصلاة.")
            appendLine()
            appendLine("الموقع الرسمي:")
            appendLine(NOOR_WEBSITE_URL)
            appendLine()
            appendLine("تنزيل أحدث إصدار Android:")
            appendLine(NOOR_DOWNLOAD_URL)
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "نُور الأَبَد — القرآن والذكر")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "مشاركة نُور الأَبَد"))
        }
    }

    val selectedFont = NoorUiFont.fromId(selectedFontId)
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "رجوع"
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "الإعدادات وعن التطبيق",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "خصص تجربة القراءة وشارك نور الأبد",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "تحديثات التطبيق",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "الإصدار المثبّت: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        when (val result = updateCheckResult) {
                            null -> Text(
                                text = if (isCheckingUpdate) "يجري التحقق من وجود تحديث…" else "اضغط للتحقق من أحدث إصدار.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            UpdateCheckResult.Failed -> Text(
                                text = "تعذر الاتصال بخادم التحديثات. تحقق من الإنترنت ثم أعد المحاولة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error
                            )
                            is UpdateCheckResult.UpToDate -> Text(
                                text = "أنت تستخدم أحدث إصدار متاح.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondary
                            )
                            is UpdateCheckResult.Available -> {
                                Text(
                                    text = "يتوفر إصدار جديد: ${result.versionName} (${result.versionCode})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.secondary
                                )
                                if (result.releaseNotes.isNotBlank()) {
                                    Text(
                                        text = result.releaseNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                if (result.forceUpdate) {
                                    Text(
                                        text = "هذا التحديث مطلوب للاستمرار في استخدام التطبيق.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.error
                                    )
                                }
                                if (downloadedUpdateFile == null) {
                                    Button(
                                        onClick = {
                                            if (!isDownloadingUpdate) {
                                                coroutineScope.launch {
                                                    isDownloadingUpdate = true
                                                    updateDownloadFailed = false
                                                    try {
                                                        downloadedUpdateFile = AppUpdateChecker.downloadAndVerify(
                                                            update = result,
                                                            cacheDir = context.cacheDir
                                                        )
                                                    } catch (_: Exception) {
                                                        updateDownloadFailed = true
                                                    } finally {
                                                        isDownloadingUpdate = false
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !isDownloadingUpdate,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            if (isDownloadingUpdate) "جارٍ تنزيل التحديث والتحقق منه…"
                                            else "تنزيل التحديث والتحقق من سلامته"
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = { installDownloadedUpdate(downloadedUpdateFile!!) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = CircleShape
                                    ) {
                                        Text("تثبيت التحديث")
                                    }
                                }
                                if (updateDownloadFailed) {
                                    Text(
                                        text = "فشل تنزيل الملف أو لم تتطابق بصمته. أعد المحاولة لاحقاً.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.error
                                    )
                                }
                                if (requiresInstallPermission) {
                                    Text(
                                        text = "فعّل السماح بتثبيت التطبيقات من هذا المصدر، ثم ارجع واضغط «تثبيت التحديث».",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                if (installLaunchFailed) {
                                    Text(
                                        text = "تعذر فتح مثبت Android. تحقق من إعدادات تثبيت التطبيقات ثم أعد المحاولة.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.error
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = ::checkForUpdates,
                            enabled = !isCheckingUpdate,
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape
                        ) {
                            Text(if (isCheckingUpdate) "جارٍ التحقق…" else "التحقق من وجود تحديث")
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "الخط العربي",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "اختر خط واجهة التطبيق. يبقى نص القرآن بخط المصحف المعتمد (أميري) حفاظاً على شكل الآيات.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "نُور الأَبَد • واجهة عربية هادئة",
                                    fontFamily = resolveNoorUiFontFamily(selectedFont.id),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = resolveNoorUiFontFamily(selectedFont.id)
                                    ),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "معاينة الخط المختار: ${selectedFont.labelArabic}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                        NoorUiFont.entries.forEach { font ->
                            val isSelected = selectedFont.id == font.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectFont(font.id) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) colors.secondaryContainer else colors.surface,
                                border = BorderStroke(
                                    if (isSelected) 1.5.dp else 0.8.dp,
                                    if (isSelected) colors.secondary else colors.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = font.labelArabic,
                                            fontFamily = resolveNoorUiFontFamily(font.id),
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = resolveNoorUiFontFamily(font.id)
                                            )
                                        )
                                        Text(
                                            text = font.descriptionArabic,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "الخط المحدد",
                                            tint = colors.secondary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "الخطوط الجديدة تُحمّل من مزوّد Google Fonts عند توفر خدمات Google والإنترنت، وتعود الواجهة تلقائياً إلى خط كايرو المحلي عند تعذّر التحميل.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "شارك التطبيق",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "أرسل الموقع الرسمي ورابط تنزيل أحدث نسخة مباشرة إلى العائلة والأصدقاء.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Button(
                            onClick = ::shareApplication,
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("مشاركة رابط التطبيق والتنزيل")
                        }
                        OutlinedButton(
                            onClick = { openExternalUrl(NOOR_WEBSITE_URL) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("فتح الموقع الرسمي")
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "عن التطبيق",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "نُور الأَبَد",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "المطوّر: anasgdxj",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = "تابع حسابات المطوّر الرسمية لمعرفة جديد التطبيق ومحتواه.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { openExternalUrl(DEVELOPER_INSTAGRAM_URL) },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape
                            ) {
                                Text("◎ إنستغرام")
                            }
                            OutlinedButton(
                                onClick = { openExternalUrl(DEVELOPER_YOUTUBE_URL) },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape
                            ) {
                                Text("▶ يوتيوب")
                            }
                            OutlinedButton(
                                onClick = { openExternalUrl(DEVELOPER_TELEGRAM_URL) },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape
                            ) {
                                Text("➤ تيليغرام")
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(90.dp))
            }
        }
    }
}
