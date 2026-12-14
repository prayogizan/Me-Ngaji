package com.uncaan.mengaji.core.data.local

import android.content.Context
import android.content.SharedPreferences

/**
 * Android implementation of [PlatformAppearancePreferencesStorage] backed by [SharedPreferences].
 *
 * Persists reader typography and global theme preferences in a private preferences file
 * (`mengaji_appearance_prefs`). Gracefully returns `null` if a preference value is missing
 * or corrupted.
 *
 * @param context Android application or activity context used to access [SharedPreferences].
 * @see AppearancePreferencesStorage
 * @see PlatformAppearancePreferencesStorage
 */
actual class PlatformAppearancePreferencesStorage(context: Context) : AppearancePreferencesStorage {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREF_NAME,
        Context.MODE_PRIVATE
    )

    actual override fun getArabicFontSizeSp(): Float? {
        if (!prefs.contains(AppearancePreferencesStorage.KEY_ARABIC_FONT_SIZE_SP)) return null
        return try {
            prefs.getFloat(AppearancePreferencesStorage.KEY_ARABIC_FONT_SIZE_SP, Float.NaN)
                .takeIf { it.isFinite() }
        } catch (_: Throwable) {
            null
        }
    }

    actual override fun saveArabicFontSizeSp(sizeSp: Float) {
        prefs.edit()
            .putFloat(AppearancePreferencesStorage.KEY_ARABIC_FONT_SIZE_SP, sizeSp)
            .apply()
    }

    actual override fun getThemeModeName(): String? {
        return try {
            prefs.getString(AppearancePreferencesStorage.KEY_THEME_MODE, null)
        } catch (_: Throwable) {
            null
        }
    }

    actual override fun saveThemeModeName(themeModeName: String) {
        prefs.edit()
            .putString(AppearancePreferencesStorage.KEY_THEME_MODE, themeModeName)
            .apply()
    }

    actual override fun clear() {
        prefs.edit()
            .remove(AppearancePreferencesStorage.KEY_ARABIC_FONT_SIZE_SP)
            .remove(AppearancePreferencesStorage.KEY_THEME_MODE)
            .apply()
    }

    private companion object {
        private const val PREF_NAME = "mengaji_appearance_prefs"
    }
}
