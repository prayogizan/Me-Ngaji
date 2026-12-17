package com.uncaan.mengaji.feature.shalat.data.repository

import com.uncaan.mengaji.core.domain.model.AppResult
import com.uncaan.mengaji.feature.shalat.data.local.OfflineCityCatalog
import com.uncaan.mengaji.feature.shalat.data.local.ShalatPreferencesStorage
import com.uncaan.mengaji.feature.shalat.data.mapper.toDomain
import com.uncaan.mengaji.feature.shalat.data.mapper.toDto
import com.uncaan.mengaji.feature.shalat.data.model.PrayerCheckInHistoryDto
import com.uncaan.mengaji.feature.shalat.data.notification.AdhanScheduler
import com.uncaan.mengaji.feature.shalat.data.sensor.CompassSensorProvider
import com.uncaan.mengaji.feature.shalat.data.sensor.LocationProvider
import com.uncaan.mengaji.feature.shalat.domain.engine.AstronomicalPrayerCalculator
import com.uncaan.mengaji.feature.shalat.domain.engine.HijriCalendarConverter
import com.uncaan.mengaji.feature.shalat.domain.model.CompassReading
import com.uncaan.mengaji.feature.shalat.domain.model.DailyPrayerSchedule
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerTimeEntry
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import com.uncaan.mengaji.feature.shalat.domain.repository.ShalatRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Production implementation of [ShalatRepository] combining offline astronomical calculations,
 * local preferences persistence, native GPS/compass sensors, and native Adhan scheduling.
 *
 * @param storage On-device preferences persistence abstraction.
 * @param locationProvider Platform GPS location resolver.
 * @param compassSensorProvider Platform True-North compass stream provider.
 * @param adhanScheduler Platform native alarm/notification scheduler.
 * @param prayerCalculator Pure Kotlin astronomical prayer time engine.
 * @param hijriConverter Pure Kotlin Gregorian-to-Hijri converter.
 * @param clock Injectable [Clock] for deterministic scheduling and tests.
 * @param ioDispatcher Dispatcher for I/O-bound storage and scheduling operations.
 */
class ShalatRepositoryImpl(
    private val storage: ShalatPreferencesStorage,
    private val locationProvider: LocationProvider,
    private val compassSensorProvider: CompassSensorProvider,
    private val adhanScheduler: AdhanScheduler,
    private val prayerCalculator: AstronomicalPrayerCalculator,
    private val hijriConverter: HijriCalendarConverter,
    private val clock: Clock = Clock.System,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ShalatRepository {

    private val _settings = MutableStateFlow(
        storage.getSettings()?.toDomain() ?: ShalatSettings()
    )

    override suspend fun getUserLocation(forceRefreshGps: Boolean): AppResult<UserLocation> =
        withContext(ioDispatcher) {
            val cached = storage.getSavedLocation()?.toDomain()
            if (!forceRefreshGps && cached != null) {
                return@withContext AppResult.Success(cached)
            }

            if (locationProvider.hasLocationPermission()) {
                when (val gpsResult = locationProvider.getCurrentLocation()) {
                    is AppResult.Success -> {
                        storage.saveLocation(gpsResult.data.toDto())
                        rescheduleAllAdhanAlertsInternal(gpsResult.data, _settings.value)
                        return@withContext gpsResult
                    }
                    is AppResult.Error -> {
                        if (!forceRefreshGps && cached != null) {
                            return@withContext AppResult.Success(cached)
                        }
                        return@withContext gpsResult
                    }
                    AppResult.Loading -> Unit
                }
            }

            if (forceRefreshGps) {
                return@withContext AppResult.Error(
                    IllegalStateException("Location permission is required to refresh GPS coordinates")
                )
            }

            val fallback = cached ?: UserLocation.DEFAULT_JAKARTA
            AppResult.Success(fallback)
        }

    override fun getCachedOrDefaultLocation(): UserLocation =
        storage.getSavedLocation()?.toDomain() ?: UserLocation.DEFAULT_JAKARTA

    override fun searchManualCities(query: String): List<UserLocation> =
        OfflineCityCatalog.search(query)

    override suspend fun saveManualLocation(location: UserLocation) = withContext(ioDispatcher) {
        storage.saveLocation(location.toDto())
        rescheduleAllAdhanAlertsInternal(location, _settings.value)
    }

    override fun observeSettings(): StateFlow<ShalatSettings> = _settings.asStateFlow()

    override suspend fun updateSettings(settings: ShalatSettings) = withContext(ioDispatcher) {
        storage.saveSettings(settings.toDto())
        _settings.value = settings
        rescheduleAllAdhanAlertsInternal(getCachedOrDefaultLocation(), settings)
    }

    override fun getDailySchedule(
        date: LocalDate,
        location: UserLocation,
        nowEpochMillis: Long
    ): DailyPrayerSchedule {
        val settings = _settings.value
        val dateIso = date.toString()
        val instants = prayerCalculator.calculatePrayerInstants(date, location, settings)
        val checkedIn = getCheckedInPrayers(dateIso)

        val rawEntries = PrayerType.entries.map { type ->
            val epoch = instants[type] ?: nowEpochMillis
            PrayerTimeEntry(
                type = type,
                timeEpochMillis = epoch,
                formattedTime = prayerCalculator.formatLocalTime(
                    epochMillis = epoch,
                    timeZoneId = location.timeZoneId,
                    use24HourFormat = settings.use24HourFormat
                ),
                isPassed = epoch <= nowEpochMillis,
                isNext = false,
                isCheckedIn = type in checkedIn,
                alertConfig = settings.alertFor(type)
            )
        }

        // Determine next obligatory prayer; if all 5 today passed, roll over to tomorrow's Fajr
        val nextFardToday = rawEntries.firstOrNull { it.type.isFard && it.timeEpochMillis > nowEpochMillis }
        val nextPrayer = nextFardToday ?: run {
            val tomorrow = date.plus(1, DateTimeUnit.DAY)
            val tomorrowInstants = prayerCalculator.calculatePrayerInstants(tomorrow, location, settings)
            val tomorrowFajrEpoch = tomorrowInstants[PrayerType.FAJR] ?: (nowEpochMillis + 3_600_000L)
            PrayerTimeEntry(
                type = PrayerType.FAJR,
                timeEpochMillis = tomorrowFajrEpoch,
                formattedTime = prayerCalculator.formatLocalTime(
                    epochMillis = tomorrowFajrEpoch,
                    timeZoneId = location.timeZoneId,
                    use24HourFormat = settings.use24HourFormat
                ),
                isPassed = false,
                isNext = true,
                isCheckedIn = false,
                alertConfig = settings.alertFor(PrayerType.FAJR)
            )
        }

        val previousPrayer = rawEntries.lastOrNull { it.type.isFard && it.timeEpochMillis <= nowEpochMillis }
            ?: run {
                val yesterday = date.minus(1, DateTimeUnit.DAY)
                val yesterdayInstants = prayerCalculator.calculatePrayerInstants(yesterday, location, settings)
                val yesterdayIshaEpoch = yesterdayInstants[PrayerType.ISHA] ?: (nowEpochMillis - 3_600_000L)
                PrayerTimeEntry(
                    type = PrayerType.ISHA,
                    timeEpochMillis = yesterdayIshaEpoch,
                    formattedTime = prayerCalculator.formatLocalTime(
                        epochMillis = yesterdayIshaEpoch,
                        timeZoneId = location.timeZoneId,
                        use24HourFormat = settings.use24HourFormat
                    ),
                    isPassed = true,
                    isNext = false,
                    isCheckedIn = false,
                    alertConfig = settings.alertFor(PrayerType.ISHA)
                )
            }

        val hydratedEntries = rawEntries.map { entry ->
            entry.copy(isNext = nextFardToday != null && entry.type == nextFardToday.type)
        }

        val windowSpan = (nextPrayer.timeEpochMillis - previousPrayer.timeEpochMillis).coerceAtLeast(1L)
        val elapsed = (nowEpochMillis - previousPrayer.timeEpochMillis).coerceIn(0L, windowSpan)
        val fraction = (elapsed.toFloat() / windowSpan.toFloat()).coerceIn(0f, 1f)

        return DailyPrayerSchedule(
            dateIso = dateIso,
            gregorianLabel = formatGregorianShortLabel(date),
            hijriDate = hijriConverter.toHijri(date, settings.hijriDayOffset),
            location = location,
            prayers = hydratedEntries,
            nextPrayer = nextPrayer,
            previousPrayer = previousPrayer,
            elapsedWindowFraction = fraction
        )
    }

    override fun observeCompass(latitude: Double, longitude: Double): Flow<CompassReading> =
        compassSensorProvider.observeCompass(latitude, longitude)

    override fun isCompassHardwareAvailable(): Boolean =
        compassSensorProvider.isSensorAvailable()

    override suspend fun togglePrayerCheckIn(
        dateIso: String,
        prayerType: PrayerType
    ): Set<PrayerType> = withContext(ioDispatcher) {
        val currentHistory = storage.getCheckInHistory()
        val updatedMap = currentHistory.checkInsByDate.toMutableMap()
        val currentSet = updatedMap[dateIso].orEmpty().toMutableSet()

        if (prayerType.name in currentSet) {
            currentSet.remove(prayerType.name)
        } else {
            currentSet.add(prayerType.name)
        }

        updatedMap[dateIso] = currentSet.toList()

        // Retain at most 30 recent calendar days to keep preferences compact
        val prunedMap = updatedMap.entries
            .sortedByDescending { it.key }
            .take(30)
            .associate { it.key to it.value }

        storage.saveCheckInHistory(PrayerCheckInHistoryDto(prunedMap))
        currentSet.mapNotNull { name -> PrayerType.entries.firstOrNull { it.name == name } }.toSet()
    }

    override fun getCheckedInPrayers(dateIso: String): Set<PrayerType> {
        val stored = storage.getCheckInHistory().checkInsByDate[dateIso].orEmpty()
        return stored.mapNotNull { name -> PrayerType.entries.firstOrNull { it.name == name } }.toSet()
    }

    override fun hasNotificationPermission(): Boolean = adhanScheduler.hasNotificationPermission()

    override fun openNotificationSettings() = adhanScheduler.openNotificationSettings()

    override suspend fun rescheduleAllAdhanAlerts() = withContext(ioDispatcher) {
        rescheduleAllAdhanAlertsInternal(getCachedOrDefaultLocation(), _settings.value)
    }

    private suspend fun rescheduleAllAdhanAlertsInternal(
        location: UserLocation,
        settings: ShalatSettings
    ) {
        val nowInstant = clock.now()
        val tz = try {
            TimeZone.of(location.timeZoneId)
        } catch (_: Throwable) {
            TimeZone.currentSystemDefault()
        }
        val today = nowInstant.toLocalDateTime(tz).date
        val nowMillis = nowInstant.toEpochMilliseconds()

        val rollingSchedules = (0 until ROLLING_SCHEDULE_DAYS).map { offset ->
            getDailySchedule(
                date = today.plus(offset, DateTimeUnit.DAY),
                location = location,
                nowEpochMillis = nowMillis
            )
        }
        adhanScheduler.scheduleUpcomingPrayers(rollingSchedules, settings)
    }

    private fun formatGregorianShortLabel(date: LocalDate): String {
        val dayName = DAY_SHORT_NAMES[date.dayOfWeek.ordinal]
        val monthName = MONTH_SHORT_NAMES[date.monthNumber - 1]
        return "$dayName, ${date.dayOfMonth} $monthName"
    }

    companion object {
        private const val ROLLING_SCHEDULE_DAYS = 6

        private val DAY_SHORT_NAMES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        private val MONTH_SHORT_NAMES = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
    }
}
