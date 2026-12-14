package com.uncaan.mengaji.core.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Unit tests verifying [AppearanceSettings] and [AppThemeMode] domain invariants:
 * boundary clamping, non-finite safety, proportional translation scaling, Harakat-safe
 * line-height ratio (`1.75f`), and size tier label mapping.
 */
class AppearanceSettingsTest {

    @Test
    fun defaults_matchCanonicalBaseline() {
        val settings = AppearanceSettings()
        assertEquals(24f, settings.arabicFontSizeSp)
        assertEquals(14f, settings.translationFontSizeSp)
        assertEquals(AppThemeMode.SYSTEM, settings.themeMode)
    }

    @Test
    fun clampArabicSp_enforcesMinMaxAndNonFiniteSafety() {
        assertEquals(18f, AppearanceSettings.clampArabicSp(10f))
        assertEquals(18f, AppearanceSettings.clampArabicSp(-5f))
        assertEquals(18f, AppearanceSettings.clampArabicSp(18f))
        assertEquals(24f, AppearanceSettings.clampArabicSp(24f))
        assertEquals(36f, AppearanceSettings.clampArabicSp(36f))
        assertEquals(36f, AppearanceSettings.clampArabicSp(48f))
        assertEquals(24f, AppearanceSettings.clampArabicSp(Float.NaN))
        assertEquals(24f, AppearanceSettings.clampArabicSp(Float.POSITIVE_INFINITY))
        assertEquals(24f, AppearanceSettings.clampArabicSp(Float.NEGATIVE_INFINITY))
    }

    @Test
    fun translationForArabic_scalesProportionallyAcrossRange() {
        assertEquals(12f, AppearanceSettings.translationForArabic(18f), absoluteTolerance = 0.01f)
        assertEquals(14f, AppearanceSettings.translationForArabic(24f), absoluteTolerance = 0.01f)
        assertEquals(16f, AppearanceSettings.translationForArabic(30f), absoluteTolerance = 0.01f)
        assertEquals(18f, AppearanceSettings.translationForArabic(36f), absoluteTolerance = 0.01f)
        // Out-of-bounds clamp cleanly
        assertEquals(12f, AppearanceSettings.translationForArabic(8f), absoluteTolerance = 0.01f)
        assertEquals(18f, AppearanceSettings.translationForArabic(72f), absoluteTolerance = 0.01f)
    }

    @Test
    fun arabicLineHeightFor_appliesHarakatSafeRatio() {
        assertEquals(31.5f, AppearanceSettings.arabicLineHeightFor(18f), absoluteTolerance = 0.01f)
        assertEquals(42f, AppearanceSettings.arabicLineHeightFor(24f), absoluteTolerance = 0.01f)
        assertEquals(56f, AppearanceSettings.arabicLineHeightFor(32f), absoluteTolerance = 0.01f)
        assertEquals(63f, AppearanceSettings.arabicLineHeightFor(36f), absoluteTolerance = 0.01f)
    }

    @Test
    fun translationLineHeightFor_appliesReadableRatioAndHandlesNonFinite() {
        assertEquals(18f, AppearanceSettings.translationLineHeightFor(12f), absoluteTolerance = 0.01f)
        assertEquals(21f, AppearanceSettings.translationLineHeightFor(14f), absoluteTolerance = 0.01f)
        assertEquals(27f, AppearanceSettings.translationLineHeightFor(18f), absoluteTolerance = 0.01f)
        assertEquals(21f, AppearanceSettings.translationLineHeightFor(Float.NaN), absoluteTolerance = 0.01f)
    }

    @Test
    fun tierLabelForArabic_mapsAllFiveTiersAccurately() {
        assertEquals("Extra Small", AppearanceSettings.tierLabelForArabic(18f))
        assertEquals("Small", AppearanceSettings.tierLabelForArabic(21f))
        assertEquals("Default", AppearanceSettings.tierLabelForArabic(24f))
        assertEquals("Large", AppearanceSettings.tierLabelForArabic(30f))
        assertEquals("Large", AppearanceSettings.tierLabelForArabic(32f))
        assertEquals("Extra Large", AppearanceSettings.tierLabelForArabic(36f))
    }

    @Test
    fun appThemeMode_fromNameOrDefault_parsesValidAndFallsBackSafely() {
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromNameOrDefault("LIGHT"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromNameOrDefault("dark"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromNameOrDefault("  System "))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromNameOrDefault(null))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromNameOrDefault(""))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromNameOrDefault("SEPIA_UNKNOWN"))
    }
}
