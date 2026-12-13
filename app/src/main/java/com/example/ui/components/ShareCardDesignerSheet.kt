package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.engine.ShareCardBitmapRenderer
import com.example.domain.engine.ShareCardPayload
import com.example.domain.engine.ShareCardThemeStyle
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareCardDesignerSheet(
    payload: ShareCardPayload,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    var selectedStyle by remember {
        mutableStateOf(
            if (noorColors.isSacredNight) ShareCardThemeStyle.SACRED_NIGHT
            else ShareCardThemeStyle.MORNING_LIGHT
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = noorColors.goldPrimary
                )
                Text(
                    text = if (isAr) "مصمّم البطاقة النورانية" else "Share Card Studio",
                    style = MaterialTheme.typography.headlineSmall,
                    color = noorColors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            // Style Theme Chooser
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShareCardThemeStyle.entries.forEach { style ->
                    val label = if (isAr) style.labelArabic else when (style) {
                        ShareCardThemeStyle.SACRED_NIGHT -> "Sacred Night"
                        ShareCardThemeStyle.MORNING_LIGHT -> "Warm Paper"
                        ShareCardThemeStyle.EMERALD_SANCTUARY -> "Deep Ink"
                    }
                    FilterChip(
                        selected = selectedStyle == style,
                        onClick = { selectedStyle = style },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.16f),
                            selectedLabelColor = noorColors.goldPrimary
                        ),
                        modifier = Modifier.testTag("share_style_${style.name}")
                    )
                }
            }

            // Live Card Preview matching rendered PNG style
            val bgBrush = Brush.verticalGradient(
                listOf(Color(selectedStyle.bgTop), Color(selectedStyle.bgBottom))
            )
            val accent = Color(selectedStyle.accentGold)
            val primaryTxt = Color(selectedStyle.textPrimary)
            val secondaryTxt = Color(selectedStyle.textSecondary)

            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgBrush)
                    .testTag("share_card_preview")
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(
                        modifier = Modifier
                            .padding(10.dp)
                            .border(0.75.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 18.dp, vertical = 22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = payload.categoryLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = payload.mainTextArabic,
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                                color = primaryTxt,
                                textAlign = TextAlign.Center
                            )
                            payload.reflectionHint?.let { hint ->
                                Text(
                                    text = hint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryTxt,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Text(
                                text = payload.attributionArabic,
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "نُور الأَبَد",
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryTxt.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    ShareCardBitmapRenderer.shareCardImage(context, payload, selectedStyle)
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = noorColors.goldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_share_card_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isAr) "تصدير ومشاركة البطاقة كصورة" else "Export & Share Card Image",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
