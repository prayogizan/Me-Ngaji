package com.uncaan.mengaji.feature.shalat.domain.usecase

import com.uncaan.mengaji.core.domain.model.AppResult
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.repository.ShalatRepository

/**
 * Toggles the daily prayed check-in status for an obligatory (Fard) prayer.
 *
 * Enforces the domain rule that non-fard solar boundaries such as [PrayerType.SUNRISE]
 * cannot be checked in toward the `X/5 Prayed Today` tally.
 *
 * @param repository The [ShalatRepository] abstraction.
 */
class TogglePrayerCheckInUseCase(
    private val repository: ShalatRepository
) {
    /**
     * Toggles check-in state for [prayerType] on [dateIso].
     *
     * @param dateIso Calendar date key (`YYYY-MM-DD`).
     * @param prayerType Target prayer entry. Must have [PrayerType.isFard] `== true`.
     * @return [AppResult.Success] with the updated checked-in set, or [AppResult.Error] for non-fard types.
     */
    suspend operator fun invoke(
        dateIso: String,
        prayerType: PrayerType
    ): AppResult<Set<PrayerType>> {
        if (!prayerType.isFard) {
            return AppResult.Error(
                IllegalArgumentException("Only obligatory (Fard) prayers can be checked in")
            )
        }
        val updated = repository.togglePrayerCheckIn(dateIso, prayerType)
        return AppResult.Success(updated)
    }
}
