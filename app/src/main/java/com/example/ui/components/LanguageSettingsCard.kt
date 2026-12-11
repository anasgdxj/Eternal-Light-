package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.NoorLocaleManager
import com.example.ui.theme.LocalNoorColors

@Composable
fun LanguageSettingsCard(
    selectedLanguageTag: String,
    onSelectLanguage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    SanctuaryCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "لغة التطبيق",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = noorColors.textPrimary
        )
        Text(
            text = "اختر لغة الواجهة أو اتركها تتبع لغة جهازك. يتغير اتجاه العرض تلقائياً للغات من اليمين إلى اليسار.",
            style = MaterialTheme.typography.bodySmall,
            color = noorColors.textSecondary
        )

        val choices = listOf(
            NoorLocaleManager.SupportedLanguage(
                NoorLocaleManager.SYSTEM_LANGUAGE,
                "لغة الجهاز",
                "System"
            )
        ) + NoorLocaleManager.supportedLanguages

        choices.chunked(2).forEach { rowChoices ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowChoices.forEach { language ->
                    val selected = selectedLanguageTag == language.tag
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) noorColors.goldPrimary.copy(alpha = 0.16f)
                        else noorColors.glassSurface,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (selected) 1.5.dp else 0.8.dp,
                            color = if (selected) noorColors.goldPrimary else noorColors.glassBorder
                        )
                    ) {
                        OutlinedButton(
                            onClick = { onSelectLanguage(language.tag) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            border = null
                        ) {
                            Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                Text(
                                    text = language.nativeName,
                                    color = noorColors.textPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    text = language.englishName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = noorColors.textSecondary
                                )
                            }
                        }
                    }
                }
                if (rowChoices.size == 1) {
                    Surface(modifier = Modifier.weight(1f), color = androidx.compose.ui.graphics.Color.Transparent) {}
                }
            }
        }
    }
}
