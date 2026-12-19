package com.example.blurshield.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import com.example.blurshield.model.BlurShieldSettings
import com.example.blurshield.model.InstalledAppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Discovers launchable user apps via [Intent.ACTION_MAIN] + [Intent.CATEGORY_LAUNCHER]
 * declared in `<queries>` (avoiding broad `QUERY_ALL_PACKAGES` permission), and provides
 * cached launcher icon bitmaps for smooth scrolling in [com.example.blurshield.ui.AppSelectionScreen].
 */
class InstalledAppsRepository(private val context: Context) {

    private val sensitiveExcludedKeywords = listOf(
        "camera",
        "gallery",
        "photos",
        "dialer",
        "phone",
        "contacts",
        "settings",
        "banking",
        "wallet"
    )

    private val iconCache = object : LruCache<String, Bitmap>(64) {}

    suspend fun loadLaunchableApps(): List<InstalledAppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launchIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                launchIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launchIntent, 0)
        }

        val selfPackage = context.packageName
        resolveInfos
            .asSequence()
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == selfPackage) return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString().trim() }
                    .getOrNull()
                    ?.takeIf { it.isNotEmpty() } ?: pkg
                val pkgLower = pkg.lowercase()
                val isSensitive = sensitiveExcludedKeywords.any { keyword -> pkgLower.contains(keyword) }
                val isRecommended = BlurShieldSettings.DEFAULT_TARGET_PACKAGES.contains(pkg)
                InstalledAppItem(
                    packageName = pkg,
                    appName = label,
                    isRecommendedTarget = isRecommended,
                    isExcludedSensitiveApp = isSensitive
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(
                compareByDescending<InstalledAppItem> { it.isRecommendedTarget }
                    .thenBy { it.isExcludedSensitiveApp }
                    .thenBy { it.appName.lowercase() }
            )
            .toList()
    }

    suspend fun loadAppIcon(packageName: String, sizePx: Int = 96): Bitmap? = withContext(Dispatchers.IO) {
        iconCache.get(packageName)?.let { return@withContext it }
        val drawable = runCatching {
            context.packageManager.getApplicationIcon(packageName)
        }.getOrNull() ?: return@withContext null

        val bitmap = drawableToBitmap(drawable, sizePx) ?: return@withContext null
        iconCache.put(packageName, bitmap)
        bitmap
    }

    private fun drawableToBitmap(drawable: Drawable, targetSizePx: Int): Bitmap? {
        return runCatching {
            if (drawable is BitmapDrawable && drawable.bitmap != null) {
                val src = drawable.bitmap
                if (src.width <= targetSizePx && src.height <= targetSizePx) {
                    return@runCatching src
                }
                return@runCatching Bitmap.createScaledBitmap(src, targetSizePx, targetSizePx, true)
            }
            val safeSize = targetSizePx.coerceIn(48, 128)
            val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        }.getOrNull()
    }
}
