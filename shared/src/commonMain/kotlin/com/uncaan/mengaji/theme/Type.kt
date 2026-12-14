package com.uncaan.mengaji.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.uncaan.mengaji.core.domain.model.AppearanceSettings
import mengaji.shared.generated.resources.Res
import mengaji.shared.generated.resources.amiri_bold
import mengaji.shared.generated.resources.amiri_regular
import org.jetbrains.compose.resources.Font

/**
 * Resolves and constructs the [FontFamily] for the Amiri Arabic and Latin font resource.
 *
 * @return The configured Amiri [FontFamily].
 */
@Composable
fun getAmiriFontFamily(): FontFamily {
    return FontFamily(
        Font(Res.font.amiri_regular, FontWeight.Normal),
        Font(Res.font.amiri_bold, FontWeight.Bold)
    )
}

/**
 * Returns the customized Material 3 [Typography] configuration for MeNgaji.
 *
 * Uses the Amiri font family for headline and title styles, and default system fonts
 * for body and label styles to maintain high readability.
 *
 * @return Configured Material 3 [Typography] instance.
 */
@Composable
fun getAppTypography(): Typography {
    val amiriFamily = getAmiriFontFamily()

    return Typography(
        headlineLarge = TextStyle(
            fontFamily = amiriFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 40.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = amiriFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = 36.sp
        ),
        titleLarge = TextStyle(
            fontFamily = amiriFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = 28.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        labelMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    )
}

/**
 * Returns the dedicated [TextStyle] tailored for rendering Quranic Arabic script.
 *
 * Configures Amiri regular font with a Harakat-safe proportional line height (`1.75x`)
 * so Arabic diacritics (*Harakat* / *Tashkeel*) never clip or collide across `18sp..36sp`.
 *
 * @param fontSizeSp Desired Quranic Arabic font size in sp. Clamped to `18f..36f`, defaulting to `24f`.
 * @return Quranic Arabic [TextStyle] with Harakat-safe line height.
 * @see AppearanceSettings.arabicLineHeightFor
 */
@Composable
fun getQuranArabicTextStyle(
    fontSizeSp: Float = AppearanceSettings.DEFAULT_ARABIC_SP
): TextStyle {
    val clamped = AppearanceSettings.clampArabicSp(fontSizeSp)
    return TextStyle(
        fontFamily = getAmiriFontFamily(),
        fontWeight = FontWeight.Normal,
        fontSize = clamped.sp,
        lineHeight = AppearanceSettings.arabicLineHeightFor(clamped).sp
    )
}

/**
 * Returns the dynamic [TextStyle] tailored for rendering Quran verse translations.
 *
 * Configures proportional line height (`1.5x`) matching the active translation font scale (`12sp..18sp`).
 *
 * @param fontSizeSp Desired translation font size in sp. Clamped to `12f..18f`, defaulting to `14f`.
 * @return Translation [TextStyle] with proportional line height.
 * @see AppearanceSettings.translationLineHeightFor
 */
@Composable
fun getTranslationTextStyle(
    fontSizeSp: Float = AppearanceSettings.DEFAULT_TRANSLATION_SP
): TextStyle {
    val clamped = if (!fontSizeSp.isFinite()) {
        AppearanceSettings.DEFAULT_TRANSLATION_SP
    } else {
        fontSizeSp.coerceIn(
            AppearanceSettings.MIN_TRANSLATION_SP,
            AppearanceSettings.MAX_TRANSLATION_SP
        )
    }
    return TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = clamped.sp,
        lineHeight = AppearanceSettings.translationLineHeightFor(clamped).sp
    )
}
