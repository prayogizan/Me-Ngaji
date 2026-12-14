package com.uncaan.mengaji.core.domain.usecase

import com.uncaan.mengaji.core.domain.repository.AppearanceRepository

/**
 * Updates and persists the Quranic Arabic font size (and its proportional translation scale).
 *
 * @param repository The [AppearanceRepository] responsible for persisting appearance settings.
 * @see AppearanceRepository
 */
class UpdateArabicFontSizeUseCase(
    private val repository: AppearanceRepository
) {

    /**
     * Clamps [sizeSp] to valid Quranic typography bounds and persists the updated preference.
     *
     * @param sizeSp Target Quranic Arabic font size in sp (`18f..36f`).
     */
    suspend operator fun invoke(sizeSp: Float) {
        repository.updateArabicFontSize(sizeSp)
    }
}
