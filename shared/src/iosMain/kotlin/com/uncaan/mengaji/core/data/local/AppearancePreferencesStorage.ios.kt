package com.uncaan.mengaji.core.data.local

import platform.Foundation.NSUserDefaults

/**
 * iOS implementation of [PlatformAppearancePreferencesStorage] backed by [NSUserDefaults].
 *
 * Guards float lookups with `objectForKey != null` because `NSUserDefaults.floatForKey`
 * returns `0.0f` for unset keys.
 *
 * @see AppearancePreferencesStorage
 * @see PlatformAppearancePreferencesStorage
 */
actual class PlatformAppearancePreferencesStorage : AppearancePreferencesStorage {

    private val userDefaults: NSUserDefaults = NSUserDefaults.standardUserDefaults

    actual override fun getArabicFontSizeSp(): Float? {
        if (userDefaults.objectForKey(AppearancePreferencesStorage.KEY_ARABIC_FONT_SIZE_SP) == null) {
            return null
        }
        return userDefaults.floatForKey(AppearancePreferencesStorage.KEY_ARABIC_FONT_SIZE_SP)
            .takeIf { it.isFinite() }
    }

    actual override fun saveArabicFontSizeSp(sizeSp: Float) {
        userDefaults.setFloat(sizeSp, forKey = AppearancePreferencesStorage.KEY_ARABIC_FONT_SIZE_SP)
    }

    actual override fun getThemeModeName(): String? {
        return userDefaults.stringForKey(AppearancePreferencesStorage.KEY_THEME_MODE)
    }

    actual override fun saveThemeModeName(themeModeName: String) {
        userDefaults.setObject(themeModeName, forKey = AppearancePreferencesStorage.KEY_THEME_MODE)
    }

    actual override fun clear() {
        userDefaults.removeObjectForKey(AppearancePreferencesStorage.KEY_ARABIC_FONT_SIZE_SP)
        userDefaults.removeObjectForKey(AppearancePreferencesStorage.KEY_THEME_MODE)
    }
}
