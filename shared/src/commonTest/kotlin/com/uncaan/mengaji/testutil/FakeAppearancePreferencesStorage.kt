package com.uncaan.mengaji.testutil

import com.uncaan.mengaji.core.data.local.AppearancePreferencesStorage

/**
 * In-memory test double implementing [AppearancePreferencesStorage] for isolated unit tests.
 *
 * Supports pre-seeding valid or corrupted values and tracks persistence invocation counts
 * without depending on Android `SharedPreferences` or iOS `NSUserDefaults`.
 *
 * @property storedArabicFontSizeSp Initial or last saved Arabic font size in sp, or `null`.
 * @property storedThemeModeName Initial or last saved theme mode name, or `null`.
 */
class FakeAppearancePreferencesStorage(
    var storedArabicFontSizeSp: Float? = null,
    var storedThemeModeName: String? = null
) : AppearancePreferencesStorage {

    /** Number of times [saveArabicFontSizeSp] was invoked. */
    var saveArabicFontSizeCount: Int = 0
        private set

    /** Number of times [saveThemeModeName] was invoked. */
    var saveThemeModeCount: Int = 0
        private set

    /** Number of times [clear] was invoked. */
    var clearCount: Int = 0
        private set

    override fun getArabicFontSizeSp(): Float? = storedArabicFontSizeSp

    override fun saveArabicFontSizeSp(sizeSp: Float) {
        saveArabicFontSizeCount++
        storedArabicFontSizeSp = sizeSp
    }

    override fun getThemeModeName(): String? = storedThemeModeName

    override fun saveThemeModeName(themeModeName: String) {
        saveThemeModeCount++
        storedThemeModeName = themeModeName
    }

    override fun clear() {
        clearCount++
        storedArabicFontSizeSp = null
        storedThemeModeName = null
    }
}
