package com.uncaan.mengaji.feature.quran.presentation.component.appearance

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uncaan.mengaji.core.domain.model.AppearanceSettings
import com.uncaan.mengaji.theme.LocalIsDarkTheme
import com.uncaan.mengaji.theme.MeNgajiTheme
import com.uncaan.mengaji.theme.MushafInkDark
import com.uncaan.mengaji.theme.MushafPaperDark
import com.uncaan.mengaji.theme.MushafPaperLight
import com.uncaan.mengaji.theme.PrimaryGreen
import com.uncaan.mengaji.theme.SecondaryGold
import com.uncaan.mengaji.theme.getQuranArabicTextStyle
import com.uncaan.mengaji.theme.getTranslationTextStyle
import kotlin.math.roundToInt

/**
 * Live interactive preview card rendering *Al-Fatihah 1:1* inside [ReaderAppearanceBottomSheet].
 *
 * Updates in real time at 60fps as the user drags [DraggableFontSizeScrubber] or taps steppers,
 * displaying both the RTL Uthmani Arabic text (with Harakat-safe `1.75x` line height) and the
 * proportionally scaled LTR English translation separated by a `14.dp` vertical buffer so Amiri
 * descenders never touch translation glyphs.
 *
 * @param arabicFontSizeSp Current draft or committed Arabic font size in sp (`18f..36f`).
 * @param translationFontSizeSp Current proportional translation font size in sp (`12f..18f`).
 * @param isDragging True while the user is actively dragging the font size scrubber thumb.
 * @param modifier Layout modifier applied to the preview card container.
 * @see DraggableFontSizeScrubber
 * @see ReaderAppearanceBottomSheet
 */
@Composable
fun LiveAyahPreviewCard(
    arabicFontSizeSp: Float,
    translationFontSizeSp: Float,
    isDragging: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val surfaceColor = if (isDark) MushafPaperDark else MushafPaperLight
    val arabicColor = if (isDark) MushafInkDark else PrimaryGreen

    val borderColor by animateColorAsState(
        targetValue = if (isDragging) SecondaryGold else SecondaryGold.copy(alpha = 0.45f),
        label = "LivePreviewBorderColor"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isDragging) 2.dp else 1.dp,
        label = "LivePreviewBorderWidth"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = surfaceColor,
        border = BorderStroke(width = borderWidth, color = borderColor),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Top Metadata Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE PREVIEW · AL-FATIHAH 1:1",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp
                    ),
                    color = SecondaryGold
                )

                Text(
                    text = "Arabic ${arabicFontSizeSp.roundToInt()}sp · Text ${translationFontSizeSp.roundToInt()}sp",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // RTL Quranic Arabic Sample (Al-Fatihah 1:1)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = SAMPLE_ARABIC_FATIHAH,
                    style = getQuranArabicTextStyle(arabicFontSizeSp),
                    color = arabicColor,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Harakat-safe vertical buffer between Amiri descenders and translation text
            Spacer(modifier = Modifier.height(14.dp))

            // LTR Proportional Translation Sample
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = SAMPLE_TRANSLATION_FATIHAH,
                    style = getTranslationTextStyle(translationFontSizeSp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private const val SAMPLE_ARABIC_FATIHAH: String = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
private const val SAMPLE_TRANSLATION_FATIHAH: String =
    "In the name of Allah, the Entirely Merciful, the Especially Merciful."

@Preview
@Composable
private fun LiveAyahPreviewCardLightPreview() {
    MeNgajiTheme(darkTheme = false) {
        LiveAyahPreviewCard(
            arabicFontSizeSp = AppearanceSettings.DEFAULT_ARABIC_SP,
            translationFontSizeSp = AppearanceSettings.DEFAULT_TRANSLATION_SP,
            isDragging = false
        )
    }
}

@Preview
@Composable
private fun LiveAyahPreviewCardDarkDraggingPreview() {
    MeNgajiTheme(darkTheme = true) {
        LiveAyahPreviewCard(
            arabicFontSizeSp = 32f,
            translationFontSizeSp = AppearanceSettings.translationForArabic(32f),
            isDragging = true
        )
    }
}
