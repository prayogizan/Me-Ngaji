package com.uncaan.mengaji.core.domain.repository

import com.uncaan.mengaji.core.domain.model.AppThemeMode
import com.uncaan.mengaji.core.domain.model.AppearanceSettings
import kotlinx.coroutines.flow.StateFlow

/**
 * Domain repository contract for observing and mutating app-wide reader appearance settings.
 *
 * Implementations reside in the data layer and persist preferences across app restarts using
 * platform-native key-value storage.
 *
 * @see AppearanceSettings
 * @see AppThemeMode
 * @see com.uncaan.mengaji.core.data.repository.AppearanceRepositoryImpl
 */
interface AppearanceRepository {

    /**
     * Reactive stream of the current [AppearanceSettings].
     *
     * Hydrated synchronously from local storage on initialization so the initial UI frame
     * renders with the user's saved theme and font scale.
     */
    val settings: StateFlow<AppearanceSettings>

    /**
     * Updates and persists the Quranic Arabic font size, automatically deriving the proportional
     * translation font size.
     *
     * Values outside `[AppearanceSettings.MIN_ARABIC_SP, AppearanceSettings.MAX_ARABIC_SP]` are
     * clamped safely.
     *
     * @param sizeSp The desired Arabic font size in sp.
     */
    suspend fun updateArabicFontSize(sizeSp: Float)

    /**
     * Updates and persists the application-wide [AppThemeMode].
     *
     * @param mode The selected [AppThemeMode] (`LIGHT`, `DARK`, or `SYSTEM`).
     */
    suspend fun updateThemeMode(mode: AppThemeMode)

    /**
     * Resets Arabic and translation font sizes back to their canonical defaults (`24sp` / `14sp`)
     * while preserving the currently selected [AppThemeMode].
     */
    suspend fun resetFontSize()
}
