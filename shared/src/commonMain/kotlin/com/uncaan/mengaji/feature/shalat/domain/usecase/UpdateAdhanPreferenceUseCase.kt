package com.uncaan.mengaji.feature.shalat.domain.usecase

import com.uncaan.mengaji.core.domain.model.AppResult
import com.uncaan.mengaji.feature.shalat.domain.engine.HijriCalendarConverter
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerAlertConfig
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings
import com.uncaan.mengaji.feature.shalat.domain.repository.ShalatRepository

/**
 * Validates and persists updated [ShalatSettings] (Adhan alerts, Muadzin reciter, calculation
 * method, Fiqh rule, and offsets) and triggers native alert rescheduling.
 *
 * @param repository The [ShalatRepository] abstraction.
 */
class UpdateAdhanPreferenceUseCase(
    private val repository: ShalatRepository
) {
    /**
     * Validates bounds on [settings] before persisting and rescheduling native alerts.
     *
     * Enforces:
     * - `hijriDayOffset` in `-2..+2`
     * - Per-prayer `minuteOffsets` in `-10..+10`
     * - Per-prayer `prePrayerMinutes` in `{0, 5, 10, 15, 30}`
     *
     * @param settings Candidate [ShalatSettings] to save.
     * @return [AppResult.Success] with saved [ShalatSettings], or [AppResult.Error] on validation failure.
     */
    suspend operator fun invoke(settings: ShalatSettings): AppResult<ShalatSettings> {
        if (settings.hijriDayOffset !in HijriCalendarConverter.MIN_DAY_OFFSET..HijriCalendarConverter.MAX_DAY_OFFSET) {
            return AppResult.Error(
                IllegalArgumentException("Hijri day offset must be between -2 and +2 days")
            )
        }
        val invalidOffset = settings.minuteOffsets.values.any { it !in MIN_MINUTE_OFFSET..MAX_MINUTE_OFFSET }
        if (invalidOffset) {
            return AppResult.Error(
                IllegalArgumentException("Manual prayer minute offsets must be between -10 and +10 minutes")
            )
        }
        val invalidPreReminder = settings.prayerAlerts.values.any {
            it.prePrayerMinutes !in PrayerAlertConfig.ALLOWED_PRE_PRAYER_MINUTES
        }
        if (invalidPreReminder) {
            return AppResult.Error(
                IllegalArgumentException("Pre-prayer reminder must be one of 0, 5, 10, 15, or 30 minutes")
            )
        }

        repository.updateSettings(settings)
        return AppResult.Success(settings)
    }

    companion object {
        /** Minimum manual minute adjustment allowed per prayer. */
        const val MIN_MINUTE_OFFSET: Int = -10

        /** Maximum manual minute adjustment allowed per prayer. */
        const val MAX_MINUTE_OFFSET: Int = 10
    }
}
