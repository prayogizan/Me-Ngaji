package com.uncaan.mengaji.feature.shalat.domain.usecase

import com.uncaan.mengaji.core.domain.model.AppResult
import com.uncaan.mengaji.feature.shalat.data.repository.ShalatRepositoryImpl
import com.uncaan.mengaji.feature.shalat.domain.engine.AstronomicalPrayerCalculator
import com.uncaan.mengaji.feature.shalat.domain.engine.HijriCalendarConverter
import com.uncaan.mengaji.feature.shalat.domain.engine.QiblaBearingCalculator
import com.uncaan.mengaji.feature.shalat.domain.model.AlertType
import com.uncaan.mengaji.feature.shalat.domain.model.CompassReading
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerAlertConfig
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.model.SensorAccuracy
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import com.uncaan.mengaji.testutil.FakeAdhanScheduler
import com.uncaan.mengaji.testutil.FakeCompassSensorProvider
import com.uncaan.mengaji.testutil.FakeLocationProvider
import com.uncaan.mengaji.testutil.FakeShalatPreferencesStorage
import com.uncaan.mengaji.testutil.FixedTestClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

class ShalatUseCasesTest {

    private fun buildRepo(
        compassProvider: FakeCompassSensorProvider = FakeCompassSensorProvider()
    ) = ShalatRepositoryImpl(
        storage = FakeShalatPreferencesStorage(),
        locationProvider = FakeLocationProvider(),
        compassSensorProvider = compassProvider,
        adhanScheduler = FakeAdhanScheduler(),
        prayerCalculator = AstronomicalPrayerCalculator(),
        hijriConverter = HijriCalendarConverter(),
        clock = FixedTestClock(1_797_404_700_000L),
        ioDispatcher = Dispatchers.Unconfined
    )

    @Test
    fun togglePrayerCheckInUseCase_rejectsSunriseNonFardBoundary() = runTest {
        val useCase = TogglePrayerCheckInUseCase(buildRepo())
        val result = useCase("2026-12-16", PrayerType.SUNRISE)
        assertTrue(result is AppResult.Error)
    }

    @Test
    fun updateAdhanPreferenceUseCase_rejectsOutOfBoundsOffsets() = runTest {
        val useCase = UpdateAdhanPreferenceUseCase(buildRepo())

        val badHijri = useCase(ShalatSettings(hijriDayOffset = 5))
        assertTrue(badHijri is AppResult.Error)

        val badMinute = useCase(ShalatSettings(minuteOffsets = mapOf(PrayerType.FAJR to 25)))
        assertTrue(badMinute is AppResult.Error)

        val badPre = useCase(
            ShalatSettings(prayerAlerts = mapOf(PrayerType.FAJR to PrayerAlertConfig(AlertType.FULL_ADHAN, 7)))
        )
        assertTrue(badPre is AppResult.Error)

        val valid = useCase(ShalatSettings(hijriDayOffset = 1))
        assertTrue(valid is AppResult.Success)
    }

    @Test
    fun observeQiblaCompassUseCase_emitsAlignedTelemetryWithinThreeDegrees() = runTest {
        val compass = FakeCompassSensorProvider()
        compass.readingsFlow.emit(CompassReading(295.0f, 0.5f, SensorAccuracy.HIGH))

        val useCase = ObserveQiblaCompassUseCase(buildRepo(compass), QiblaBearingCalculator())
        val telemetry = useCase(UserLocation.DEFAULT_JAKARTA).first()

        assertTrue(telemetry.isAligned)
    }
}
