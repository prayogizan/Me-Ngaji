package com.uncaan.mengaji.core.domain.model

/**
 * Supported global appearance theme modes for MeNgaji.
 *
 * Determines whether [com.uncaan.mengaji.theme.MeNgajiTheme] renders a forced light palette,
 * a forced dark palette, or follows the host operating system's theme setting.
 *
 * @see AppearanceSettings
 */
enum class AppThemeMode {
    /** Always render the light Emerald & Gold theme regardless of OS setting. */
    LIGHT,

    /** Always render the dark Slate & Deep Mushaf Emerald theme regardless of OS setting. */
    DARK,

    /** Automatically follow the host OS dark/light theme preference. */
    SYSTEM;

    companion object {
        /**
         * Resolves an [AppThemeMode] from its persisted enum [name], defaulting safely to [SYSTEM].
         *
         * @param name The persisted mode name (case-insensitive), or `null` if unset.
         * @return The matching [AppThemeMode], or [SYSTEM] when [name] is `null` or unrecognized.
         */
        fun fromNameOrDefault(name: String?): AppThemeMode {
            if (name.isNullOrBlank()) return SYSTEM
            return entries.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) } ?: SYSTEM
        }
    }
}

/**
 * Pure domain model representing the user's persisted reader typography and global theme preferences.
 *
 * Carries zero framework or serialization dependencies. Font sizes are constrained to safe
 * ergonomic bounds (`18sp..36sp` Arabic, `12sp..18sp` translation) with Harakat-safe line-height
 * multipliers to prevent vertical diacritic clipping.
 *
 * @property arabicFontSizeSp Quranic Arabic script size in scalable pixels (`18f..36f`).
 * @property translationFontSizeSp Translation body size in scalable pixels (`12f..18f`).
 * @property themeMode Selected application-wide [AppThemeMode].
 * @see AppThemeMode
 */
data class AppearanceSettings(
    val arabicFontSizeSp: Float = DEFAULT_ARABIC_SP,
    val translationFontSizeSp: Float = DEFAULT_TRANSLATION_SP,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM
) {
    companion object {
        /** Minimum supported Quranic Arabic font size in sp. */
        const val MIN_ARABIC_SP: Float = 18f

        /** Maximum supported Quranic Arabic font size in sp. */
        const val MAX_ARABIC_SP: Float = 36f

        /** Default Quranic Arabic font size in sp. */
        const val DEFAULT_ARABIC_SP: Float = 24f

        /** Step increment/decrement in sp for `A−` and `A+` accessible stepper buttons. */
        const val STEP_ARABIC_SP: Float = 2f

        /** Minimum proportional translation font size in sp. */
        const val MIN_TRANSLATION_SP: Float = 12f

        /** Maximum proportional translation font size in sp. */
        const val MAX_TRANSLATION_SP: Float = 18f

        /** Default translation font size in sp (corresponding to [DEFAULT_ARABIC_SP]). */
        const val DEFAULT_TRANSLATION_SP: Float = 14f

        /** Harakat-safe line-height multiplier applied to Arabic font size (`1.75x`). */
        const val HARAKAT_LINE_HEIGHT_MULTIPLIER: Float = 1.75f

        /** Line-height multiplier applied to translation text (`1.5x`). */
        const val TRANSLATION_LINE_HEIGHT_MULTIPLIER: Float = 1.5f

        /** Canonical tactile detent positions (in sp) along the draggable font size scrubber. */
        val DETENT_VALUES_SP: List<Float> = listOf(18f, 21f, 24f, 30f, 36f)

        /**
         * Clamps an arbitrary [sizeSp] value into the valid Quranic Arabic range (`18f..36f`).
         *
         * Non-finite inputs (`NaN`, `Infinity`) safely fall back to [DEFAULT_ARABIC_SP].
         *
         * @param sizeSp The candidate Arabic font size in sp.
         * @return A finite size clamped to `[MIN_ARABIC_SP, MAX_ARABIC_SP]`.
         */
        fun clampArabicSp(sizeSp: Float): Float {
            if (!sizeSp.isFinite()) return DEFAULT_ARABIC_SP
            return sizeSp.coerceIn(MIN_ARABIC_SP, MAX_ARABIC_SP)
        }

        /**
         * Computes the proportional translation font size (`12sp..18sp`) for a given [arabicSp].
         *
         * Maps `[MIN_ARABIC_SP, MAX_ARABIC_SP]` linearly onto `[MIN_TRANSLATION_SP, MAX_TRANSLATION_SP]`.
         *
         * @param arabicSp The Quranic Arabic font size in sp.
         * @return The corresponding translation font size in sp (`12f..18f`).
         */
        fun translationForArabic(arabicSp: Float): Float {
            val clamped = clampArabicSp(arabicSp)
            val fraction = ((clamped - MIN_ARABIC_SP) / (MAX_ARABIC_SP - MIN_ARABIC_SP))
                .coerceIn(0f, 1f)
            return MIN_TRANSLATION_SP + (fraction * (MAX_TRANSLATION_SP - MIN_TRANSLATION_SP))
        }

        /**
         * Computes the Harakat-safe line height in sp for a given [arabicSp].
         *
         * @param arabicSp The Quranic Arabic font size in sp.
         * @return The line height in sp (`clampArabicSp(arabicSp) * 1.75f`).
         */
        fun arabicLineHeightFor(arabicSp: Float): Float {
            return clampArabicSp(arabicSp) * HARAKAT_LINE_HEIGHT_MULTIPLIER
        }

        /**
         * Computes the readable line height in sp for a given [translationSp].
         *
         * @param translationSp The translation font size in sp.
         * @return The line height in sp (`clampedTranslationSp * 1.5f`).
         */
        fun translationLineHeightFor(translationSp: Float): Float {
            val clamped = if (!translationSp.isFinite()) {
                DEFAULT_TRANSLATION_SP
            } else {
                translationSp.coerceIn(MIN_TRANSLATION_SP, MAX_TRANSLATION_SP)
            }
            return clamped * TRANSLATION_LINE_HEIGHT_MULTIPLIER
        }

        /**
         * Resolves the human-readable size tier label for a given [arabicSp].
         *
         * @param arabicSp The Quranic Arabic font size in sp.
         * @return One of `"Extra Small"`, `"Small"`, `"Default"`, `"Large"`, or `"Extra Large"`.
         */
        fun tierLabelForArabic(arabicSp: Float): String {
            val clamped = clampArabicSp(arabicSp)
            return when {
                clamped < 20f -> "Extra Small"
                clamped < 23f -> "Small"
                clamped < 27f -> "Default"
                clamped < 34f -> "Large"
                else -> "Extra Large"
            }
        }
    }
}
