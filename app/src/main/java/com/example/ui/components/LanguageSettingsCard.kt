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
import androidx.compose.ui.res.stringResource
import com.example.R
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
            text = stringResource(R.string.language_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = noorColors.textPrimary
        )
        Text(
            text = stringResource(R.string.language_description),
            style = MaterialTheme.typography.bodySmall,
            color = noorColors.textSecondary
        )

        val choices = listOf(
            NoorLocaleManager.SupportedLanguage(
                NoorLocaleManager.SYSTEM_LANGUAGE,
                stringResource(R.string.language_system),
                stringResource(R.string.language_system_english)
            ),
            NoorLocaleManager.SupportedLanguage("ar", stringResource(R.string.language_ar), stringResource(R.string.language_ar_english)),
            NoorLocaleManager.SupportedLanguage("tr", stringResource(R.string.language_tr), stringResource(R.string.language_tr_english)),
            NoorLocaleManager.SupportedLanguage("en", stringResource(R.string.language_en), stringResource(R.string.language_en_english)),
            NoorLocaleManager.SupportedLanguage("de", stringResource(R.string.language_de), stringResource(R.string.language_de_english)),
            NoorLocaleManager.SupportedLanguage("fr", stringResource(R.string.language_fr), stringResource(R.string.language_fr_english)),
            NoorLocaleManager.SupportedLanguage("id", stringResource(R.string.language_id), stringResource(R.string.language_id_english)),
            NoorLocaleManager.SupportedLanguage("ur", stringResource(R.string.language_ur), stringResource(R.string.language_ur_english))
        )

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
