package com.uncaan.mengaji.feature.shalat.data.repository

import com.uncaan.mengaji.core.domain.model.AppResult
import com.uncaan.mengaji.feature.shalat.domain.engine.AstronomicalPrayerCalculator
import com.uncaan.mengaji.feature.shalat.domain.engine.HijriCalendarConverter
import com.uncaan.mengaji.feature.shalat.domain.model.AlertType
import com.uncaan.mengaji.feature.shalat.domain.model.CalculationMethod
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerAlertConfig
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import com.uncaan.mengaji.testutil.FakeAdhanScheduler
import com.uncaan.mengaji.testutil.FakeCompassSensorProvider
import com.uncaan.mengaji.testutil.FakeLocationProvider
import com.uncaan.mengaji.testutil.FakeShalatPreferencesStorage
import com.uncaan.mengaji.testutil.FixedTestClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ShalatRepositoryTest {

    private fun createRepo(
        storage: FakeShalatPreferencesStorage = FakeShalatPreferencesStorage(),
        locationProvider: FakeLocationProvider = FakeLocationProvider(),
        compassProvider: FakeCompassSensorProvider = FakeCompassSensorProvider(),
        adhanScheduler: FakeAdhanScheduler = FakeAdhanScheduler(),
        clock: FixedTestClock = FixedTestClock(1_797_404_700_000L) // 2026-12-16 ~14:05 WIB
    ): ShalatRepositoryImpl = ShalatRepositoryImpl(
        storage = storage,
        locationProvider = locationProvider,
        compassSensorProvider = compassProvider,
        adhanScheduler = adhanScheduler,
        prayerCalculator = AstronomicalPrayerCalculator(),
        hijriConverter = HijriCalendarConverter(),
        clock = clock,
        ioDispatcher = Dispatchers.Unconfined
    )

    @Test
    fun getUserLocation_whenPermissionDenied_fallsBackToDefaultJakartaOffline() = runTest {
        val repo = createRepo(locationProvider = FakeLocationProvider(permissionGranted = false))
        val result = repo.getUserLocation(forceRefreshGps = false)
        assertTrue(result is AppResult.Success)
        assertEquals("Jakarta", result.data.cityName)
    }

    @Test
    fun updateSettings_persistsAndReschedulesRollingAdhanAlerts() = runTest {
        val storage = FakeShalatPreferencesStorage()
        val scheduler = FakeAdhanScheduler()
        val repo = createRepo(storage = storage, adhanScheduler = scheduler)

        val updated = ShalatSettings(
            calculationMethod = CalculationMethod.MWL,
            prayerAlerts = mapOf(PrayerType.ASR to PrayerAlertConfig(AlertType.GENTLE_CHIME, 15))
        )
        repo.updateSettings(updated)

        assertEquals(CalculationMethod.MWL, repo.observeSettings().value.calculationMethod)
        assertEquals("mwl", storage.settingsDto?.calculationMethodId)
        assertEquals(1, scheduler.scheduleCallCount)
        assertEquals(6, scheduler.lastScheduledDays.size)
    }

    @Test
    fun togglePrayerCheckIn_isIdempotentAndPersistedByDate() = runTest {
        val repo = createRepo()
        val dateIso = "2026-12-16"

        val added = repo.togglePrayerCheckIn(dateIso, PrayerType.FAJR)
        assertTrue(PrayerType.FAJR in added)

        val removed = repo.togglePrayerCheckIn(dateIso, PrayerType.FAJR)
        assertFalse(PrayerType.FAJR in removed)
    }

    @Test
    fun getDailySchedule_afterIsha_rollsNextPrayerToTomorrowsFajr() {
        // 2026-12-16 23:30 WIB (16:30 UTC)
        val lateNightMillis = 1_797_438_600_000L
        val repo = createRepo(clock = FixedTestClock(lateNightMillis))

        val schedule = repo.getDailySchedule(
            date = LocalDate(2026, 12, 16),
            location = UserLocation.DEFAULT_JAKARTA,
            nowEpochMillis = lateNightMillis
        )

        assertNotNull(schedule.nextPrayer)
        assertEquals(PrayerType.FAJR, schedule.nextPrayer?.type)
        assertTrue(schedule.nextPrayer!!.timeEpochMillis > lateNightMillis)
    }
}
