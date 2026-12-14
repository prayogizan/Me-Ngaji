package com.uncaan.mengaji.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.uncaan.mengaji.core.domain.model.AppearanceSettings

private val LightColorScheme = lightColorScheme(
    primary = PrimaryGreen,
    onPrimary = Color.White,
    primaryContainer = PrimaryGreenLight,
    onPrimaryContainer = Color.White,
    secondary = SecondaryGold,
    onSecondary = Color.Black,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outlineVariant = OutlineVariantLight
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryGreenDarkSurface,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryGreenDark,
    onPrimaryContainer = TextPrimaryDark,
    secondary = SecondaryGold,
    onSecondary = Color.Black,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outlineVariant = OutlineVariantDark
)

/**
 * Ambient [CompositionLocalProvider] token carrying the active [AppearanceSettings].
 *
 * Uses [compositionLocalOf] so font size and theme updates recompose only composables that
 * read `LocalAppearanceSettings.current` rather than forcing a full-tree invalidation.
 *
 * @see AppearanceSettings
 * @see MeNgajiTheme
 */
val LocalAppearanceSettings = compositionLocalOf { AppearanceSettings() }

/**
 * Ambient [CompositionLocalProvider] token carrying the resolved dark theme state (`true` for dark).
 *
 * Leaf composables needing theme-aware semantic colors (such as Mushaf paper `#FFFDF7` vs. `#0A2E24`)
 * MUST read `LocalIsDarkTheme.current` instead of calling [isSystemInDarkTheme] directly, so explicit
 * user Light/Dark overrides are always respected.
 *
 * @see MeNgajiTheme
 */
val LocalIsDarkTheme = compositionLocalOf { false }

/**
 * Root Material 3 theme wrapper for the MeNgaji application.
 *
 * Automatically adapts between [LightColorScheme] and [DarkColorScheme] based on the
 * resolved [darkTheme] flag, configures typography with the Amiri font family, and provides
 * [LocalAppearanceSettings] and [LocalIsDarkTheme] to the composition tree.
 *
 * @param darkTheme Whether dark color scheme should be rendered. Defaults to system setting via [isSystemInDarkTheme].
 * @param appearanceSettings Active reader appearance settings propagated via [LocalAppearanceSettings].
 * @param content The composable tree to be themed.
 * @see getAppTypography
 * @see LocalAppearanceSettings
 * @see LocalIsDarkTheme
 */
@Composable
fun MeNgajiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    appearanceSettings: AppearanceSettings = AppearanceSettings(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val typography = getAppTypography()

    CompositionLocalProvider(
        LocalAppearanceSettings provides appearanceSettings,
        LocalIsDarkTheme provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
