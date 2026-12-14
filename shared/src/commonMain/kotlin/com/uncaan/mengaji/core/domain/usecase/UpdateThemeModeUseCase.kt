package com.uncaan.mengaji.core.domain.usecase

import com.uncaan.mengaji.core.domain.model.AppThemeMode
import com.uncaan.mengaji.core.domain.repository.AppearanceRepository

/**
 * Updates and persists the global application [AppThemeMode].
 *
 * @param repository The [AppearanceRepository] responsible for persisting appearance settings.
 * @see AppearanceRepository
 * @see AppThemeMode
 */
class UpdateThemeModeUseCase(
    private val repository: AppearanceRepository
) {

    /**
     * Persists [mode] and emits the updated theme state to all active collectors.
     *
     * @param mode Selected [AppThemeMode] (`LIGHT`, `DARK`, or `SYSTEM`).
     */
    suspend operator fun invoke(mode: AppThemeMode) {
        repository.updateThemeMode(mode)
    }
}
