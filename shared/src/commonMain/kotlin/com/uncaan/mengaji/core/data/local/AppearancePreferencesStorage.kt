package com.uncaan.mengaji.core.data.local

/**
 * Local key-value storage abstraction for persisting app-wide reader appearance settings.
 *
 * Provides synchronous primitive reads and writes backed by platform-native preferences:
 * - **Android:** Backed by `android.content.SharedPreferences` (`mengaji_appearance_prefs`).
 * - **iOS:** Backed by `platform.Foundation.NSUserDefaults.standardUserDefaults`.
 *
 * Designed as an interface with a platform-specific [PlatformAppearancePreferencesStorage]
 * implementation so unit tests in `commonTest` can substitute an in-memory fake.
 *
 * @see PlatformAppearancePreferencesStorage
 */
interface AppearancePreferencesStorage {

    /**
     * Retrieves the persisted Quranic Arabic font size in sp, or `null` if unset or corrupted.
     *
     * @return Persisted Arabic font size in sp, or `null`.
     */
    fun getArabicFontSizeSp(): Float?

    /**
     * Persists the Quranic Arabic font size in sp.
     *
     * @param sizeSp The font size in sp to store.
     */
    fun saveArabicFontSizeSp(sizeSp: Float)

    /**
     * Retrieves the persisted theme mode enum name, or `null` if unset.
     *
     * @return Persisted theme mode name (e.g., `"LIGHT"`, `"DARK"`, `"SYSTEM"`), or `null`.
     */
    fun getThemeModeName(): String?

    /**
     * Persists the selected theme mode enum name.
     *
     * @param themeModeName The canonical enum name of the theme mode.
     */
    fun saveThemeModeName(themeModeName: String)

    /**
     * Clears all persisted appearance preferences.
     */
    fun clear()

    companion object {
        /** Preference key for the persisted Quranic Arabic font size in sp. */
        const val KEY_ARABIC_FONT_SIZE_SP: String = "mengaji_appearance_arabic_font_sp_v1"

        /** Preference key for the persisted [com.uncaan.mengaji.core.domain.model.AppThemeMode] name. */
        const val KEY_THEME_MODE: String = "mengaji_appearance_theme_mode_v1"
    }
}

/**
 * Platform-specific native implementation of [AppearancePreferencesStorage].
 *
 * - **Android:** Backed by `android.content.SharedPreferences`.
 * - **iOS:** Backed by `platform.Foundation.NSUserDefaults`.
 *
 * @see AppearancePreferencesStorage
 */
expect class PlatformAppearancePreferencesStorage : AppearancePreferencesStorage {
    override fun getArabicFontSizeSp(): Float?
    override fun saveArabicFontSizeSp(sizeSp: Float)
    override fun getThemeModeName(): String?
    override fun saveThemeModeName(themeModeName: String)
    override fun clear()
}
