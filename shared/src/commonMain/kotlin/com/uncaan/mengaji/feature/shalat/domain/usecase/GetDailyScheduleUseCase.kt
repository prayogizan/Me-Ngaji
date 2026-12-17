package com.uncaan.mengaji.feature.shalat.domain.usecase

import com.uncaan.mengaji.feature.shalat.domain.model.DailyPrayerSchedule
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import com.uncaan.mengaji.feature.shalat.domain.repository.ShalatRepository
import kotlinx.datetime.LocalDate

/**
 * Computes the complete daily prayer schedule for a specific [LocalDate] and [UserLocation].
 *
 * Delegates astronomical calculation, Hijri conversion, and check-in hydration to
 * [ShalatRepository], guaranteeing sub-200ms offline execution.
 *
 * @param repository The [ShalatRepository] abstraction.
 * @see ShalatRepository.getDailySchedule
 */
class GetDailyScheduleUseCase(
    private val repository: ShalatRepository
) {
    /**
     * Computes the [DailyPrayerSchedule] for [date] at [location] relative to [nowEpochMillis].
     *
     * @param date Target Gregorian date.
     * @param location User coordinates and timezone.
     * @param nowEpochMillis Reference timestamp in UTC epoch milliseconds.
     * @return Hydrated [DailyPrayerSchedule].
     */
    operator fun invoke(
        date: LocalDate,
        location: UserLocation,
        nowEpochMillis: Long
    ): DailyPrayerSchedule = repository.getDailySchedule(
        date = date,
        location = location,
        nowEpochMillis = nowEpochMillis
    )
}
