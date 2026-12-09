package com.example.domain.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.example.R

enum class NoorAppIconStyle(
    val id: String,
    val titleArabic: String,
    val subtitleArabic: String,
    val aliasClassName: String,
    @DrawableRes val previewBgRes: Int?,
    @DrawableRes val previewFgRes: Int
) {
    MISHKAT_EMERALD(
        id = "mishkat_emerald",
        titleArabic = "مِشكاة النور",
        subtitleArabic = "محراب زمردي",
        aliasClassName = "com.example.LauncherMishkat",
        previewBgRes = null,
        previewFgRes = R.drawable.noor_mishkat_fg
    ),
    CELESTIAL_NIGHT(
        id = "celestial_night",
        titleArabic = "الليل القدسي",
        subtitleArabic = "هلال ومصحف",
        aliasClassName = "com.example.LauncherNight",
        previewBgRes = R.drawable.ic_launcher_night_bg,
        previewFgRes = R.drawable.ic_launcher_night_fg
    ),
    SACRED_STAR(
        id = "sacred_star",
        titleArabic = "النجمة الثمانية",
        subtitleArabic = "ربُع الحزب",
        aliasClassName = "com.example.LauncherStar",
        previewBgRes = R.drawable.ic_launcher_star_bg,
        previewFgRes = R.drawable.ic_launcher_star_fg
    )
}

object AppIconSwitchManager {
    fun currentActiveStyle(context: Context): NoorAppIconStyle {
        val pm = context.packageManager
        NoorAppIconStyle.entries.forEach { style ->
            val component = ComponentName(context.packageName, style.aliasClassName)
            val state = runCatching { pm.getComponentEnabledSetting(component) }.getOrNull()
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return style
            }
        }
        return NoorAppIconStyle.MISHKAT_EMERALD
    }

    fun applyStyle(context: Context, target: NoorAppIconStyle): Boolean {
        val pm = context.packageManager
        return runCatching {
            NoorAppIconStyle.entries.forEach { style ->
                val component = ComponentName(context.packageName, style.aliasClassName)
                val nextState = if (style == target) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                pm.setComponentEnabledSetting(
                    component,
                    nextState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }.isSuccess
    }
}
