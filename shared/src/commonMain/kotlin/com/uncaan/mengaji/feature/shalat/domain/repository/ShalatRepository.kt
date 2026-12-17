package com.uncaan.mengaji.feature.shalat.domain.repository

import com.uncaan.mengaji.core.domain.model.AppResult
import com.uncaan.mengaji.feature.shalat.domain.model.CompassReading
import com.uncaan.mengaji.feature.shalat.domain.model.DailyPrayerSchedule
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.LocalDate

/**
 * Domain repository contract for Daily Shalat schedules, Qibla compass telemetry,
 * location resolution, prayer check-ins, and Adhan notification scheduling.
 *
 * Implementations reside in the data layer and are injected via Koin.
 */
interface ShalatRepository {

    /**
     * Resolves the active [UserLocation], preferring persisted coordinates unless
     * [forceRefreshGps] is requested. Falls back to the cached location or default city
     * when GPS is unavailable or denied.
     *
     * @param forceRefreshGps When `true`, queries native GPS hardware before falling back.
     * @return [AppResult.Success] with resolved [UserLocation] or [AppResult.Error] if GPS failed.
     */
    suspend fun getUserLocation(forceRefreshGps: Boolean = false): AppResult<UserLocation>

    /**
     * Returns the current cached or default [UserLocation] synchronously for immediate offline render.
     *
     * @return Last persisted [UserLocation], or [UserLocation.DEFAULT_JAKARTA] if none saved.
     */
    fun getCachedOrDefaultLocation(): UserLocation

    /**
     * Searches the bundled offline catalog of major global and Indonesian cities.
     *
     * @param query Free-text filter matched against city or country name.
     * @return Filtered list of [UserLocation] entries.
     */
    fun searchManualCities(query: String = ""): List<UserLocation>

    /**
     * Persists a manually selected [UserLocation] and reschedules upcoming Adhan alerts.
     *
     * @param location Selected city coordinates and timezone.
     */
    suspend fun saveManualLocation(location: UserLocation)

    /**
     * Observes the active [ShalatSettings] configuration as an immutable [StateFlow].
     *
     * @return Reactive [StateFlow] of [ShalatSettings].
     */
    fun observeSettings(): StateFlow<ShalatSettings>

    /**
     * Persists updated [ShalatSettings] and reschedules native Adhan alarms/notifications.
     *
     * @param settings New calculation, Fiqh, Muadzin, and per-prayer alert preferences.
     */
    suspend fun updateSettings(settings: ShalatSettings)

    /**
     * Computes the complete [DailyPrayerSchedule] for [date] at the current [location]
     * relative to [nowEpochMillis].
     *
     * @param date Target Gregorian date.
     * @param location Geographic coordinates and timezone.
     * @param nowEpochMillis Current wall-clock instant in UTC epoch milliseconds.
     * @return Computed [DailyPrayerSchedule] including next prayer and elapsed progress.
     */
    fun getDailySchedule(
        date: LocalDate,
        location: UserLocation,
        nowEpochMillis: Long
    ): DailyPrayerSchedule

    /**
     * Observes live True-North compass readings for the given geographic coordinates.
     *
     * @param latitude User's latitude for geomagnetic declination correction.
     * @param longitude User's longitude for geomagnetic declination correction.
     * @return Cold [Flow] of [CompassReading] that unregisters native sensors upon cancellation.
     */
    fun observeCompass(latitude: Double, longitude: Double): Flow<CompassReading>

    /**
     * Reports whether magnetometer compass hardware is available on the current device.
     *
     * @return `true` if compass sensors are present; `false` otherwise.
     */
    fun isCompassHardwareAvailable(): Boolean

    /**
     * Toggles the prayed check-in state for [prayerType] on [dateIso] (`YYYY-MM-DD`).
     *
     * @param dateIso Calendar date key (`YYYY-MM-DD`).
     * @param prayerType Obligatory [PrayerType] to toggle.
     * @return Updated set of checked-in [PrayerType]s for [dateIso].
     */
    suspend fun togglePrayerCheckIn(dateIso: String, prayerType: PrayerType): Set<PrayerType>

    /**
     * Returns the persisted set of checked-in prayers for [dateIso].
     *
     * @param dateIso Calendar date key (`YYYY-MM-DD`).
     * @return Set of [PrayerType]s marked as prayed.
     */
    fun getCheckedInPrayers(dateIso: String): Set<PrayerType>

    /**
     * Reports whether the app currently holds OS permission to post Adhan notifications.
     *
     * @return `true` if notifications are permitted.
     */
    fun hasNotificationPermission(): Boolean

    /**
     * Opens the platform system settings page for notification/alarm permissions.
     */
    fun openNotificationSettings()

    /**
     * Recomputes upcoming schedules (rolling 7-day window) and registers native alerts.
     */
    suspend fun rescheduleAllAdhanAlerts()
}
