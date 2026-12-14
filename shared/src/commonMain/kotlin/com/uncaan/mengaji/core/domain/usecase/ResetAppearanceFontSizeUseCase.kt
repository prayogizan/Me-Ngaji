package com.uncaan.mengaji.core.domain.usecase

import com.uncaan.mengaji.core.domain.repository.AppearanceRepository

/**
 * Resets reader typography sizes back to canonical defaults (`24sp` Arabic / `14sp` translation)
 * while preserving the user's active theme mode.
 *
 * @param repository The [AppearanceRepository] responsible for persisting appearance settings.
 * @see AppearanceRepository
 */
class ResetAppearanceFontSizeUseCase(
    private val repository: AppearanceRepository
) {

    /**
     * Executes the typography reset operation.
     */
    suspend operator fun invoke() {
        repository.resetFontSize()
    }
}
