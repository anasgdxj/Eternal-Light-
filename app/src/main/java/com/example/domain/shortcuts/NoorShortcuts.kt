package com.example.domain.shortcuts

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.notifications.NoorNotificationHelper

object NoorShortcuts {
    fun syncDynamicShortcuts(context: Context) {
        runCatching {
            val shortcuts = listOf(
                buildShortcut(
                    context = context,
                    id = "noor_shortcut_resume_quran",
                    shortLabel = "متابعة التلاوة",
                    longLabel = "متابعة آخر آية في المصحف الشريف",
                    targetRoute = "quran_resume",
                    iconRes = R.drawable.ic_shortcut_quran,
                    rank = 0
                ),
                buildShortcut(
                    context = context,
                    id = "noor_shortcut_tasbih",
                    shortLabel = "مسبحة النور",
                    longLabel = "فتح مسبحة النور للتسبيح",
                    targetRoute = "dhikr",
                    iconRes = R.drawable.ic_shortcut_tasbih,
                    rank = 1
                ),
                buildShortcut(
                    context = context,
                    id = "noor_shortcut_morning_adhkar",
                    shortLabel = "أذكار الصباح",
                    longLabel = "قراءة أذكار الصباح المأثورة",
                    targetRoute = "adhkar_morning",
                    iconRes = R.drawable.ic_shortcut_morning,
                    rank = 2
                ),
                buildShortcut(
                    context = context,
                    id = "noor_shortcut_evening_adhkar",
                    shortLabel = "أذكار المساء",
                    longLabel = "قراءة أذكار المساء المأثورة",
                    targetRoute = "adhkar_evening",
                    iconRes = R.drawable.ic_shortcut_evening,
                    rank = 3
                )
            )
            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        }
    }

    private fun buildShortcut(
        context: Context,
        id: String,
        shortLabel: String,
        longLabel: String,
        targetRoute: String,
        @DrawableRes iconRes: Int,
        rank: Int
    ): ShortcutInfoCompat {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(NoorNotificationHelper.EXTRA_TARGET_ROUTE, targetRoute)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return ShortcutInfoCompat.Builder(context, id)
            .setShortLabel(shortLabel)
            .setLongLabel(longLabel)
            .setIcon(IconCompat.createWithResource(context, iconRes))
            .setIntent(intent)
            .setRank(rank)
            .build()
    }
}
