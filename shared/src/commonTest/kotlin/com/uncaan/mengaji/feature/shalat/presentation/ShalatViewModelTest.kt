package com.uncaan.mengaji.feature.shalat.presentation

import com.uncaan.mengaji.feature.shalat.data.local.OfflineCityCatalog
import com.uncaan.mengaji.feature.shalat.data.repository.ShalatRepositoryImpl
import com.uncaan.mengaji.feature.shalat.domain.engine.AstronomicalPrayerCalculator
import com.uncaan.mengaji.feature.shalat.domain.engine.HijriCalendarConverter
import com.uncaan.mengaji.feature.shalat.domain.engine.QiblaBearingCalculator
import com.uncaan.mengaji.feature.shalat.domain.model.AlertType
import com.uncaan.mengaji.feature.shalat.domain.model.CompassReading
import com.uncaan.mengaji.feature.shalat.domain.model.MuadzinReciter
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerAlertConfig
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.model.SensorAccuracy
import com.uncaan.mengaji.feature.shalat.domain.usecase.GetDailyScheduleUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.ObserveQiblaCompassUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.ResolveLocationUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.TogglePrayerCheckInUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.UpdateAdhanPreferenceUseCase
import com.uncaan.mengaji.testutil.FakeAdhanScheduler
import com.uncaan.mengaji.testutil.FakeCompassSensorProvider
import com.uncaan.mengaji.testutil.FakeLocationProvider
import com.uncaan.mengaji.testutil.FakeShalatAudioPlayer
import com.uncaan.mengaji.testutil.FakeShalatPreferencesStorage
import com.uncaan.mengaji.testutil.FixedTestClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ShalatViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var storage: FakeShalatPreferencesStorage
    private lateinit var locationProvider: FakeLocationProvider
    private lateinit var compassProvider: FakeCompassSensorProvider
    private lateinit var adhanScheduler: FakeAdhanScheduler
    private lateinit var audioPlayer: FakeShalatAudioPlayer
    private lateinit var clock: FixedTestClock
    private lateinit var viewModel: ShalatViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        storage = FakeShalatPreferencesStorage()
        locationProvider = FakeLocationProvider()
        compassProvider = FakeCompassSensorProvider()
        adhanScheduler = FakeAdhanScheduler()
        audioPlayer = FakeShalatAudioPlayer()
        clock = FixedTestClock(1_797_404_700_000L) // 2026-12-16 ~14:05 WIB

        val qiblaCalc = QiblaBearingCalculator()
        val repository = ShalatRepositoryImpl(
            storage = storage,
            locationProvider = locationProvider,
            compassSensorProvider = compassProvider,
            adhanScheduler = adhanScheduler,
            prayerCalculator = AstronomicalPrayerCalculator(),
            hijriConverter = HijriCalendarConverter(),
            clock = clock,
            ioDispatcher = testDispatcher
        )

        viewModel = ShalatViewModel(
            repository = repository,
            getDailyScheduleUseCase = GetDailyScheduleUseCase(repository),
            observeQiblaCompassUseCase = ObserveQiblaCompassUseCase(repository, qiblaCalc),
            updateAdhanPreferenceUseCase = UpdateAdhanPreferenceUseCase(repository),
            togglePrayerCheckInUseCase = TogglePrayerCheckInUseCase(repository),
            resolveLocationUseCase = ResolveLocationUseCase(repository),
            audioPlayer = audioPlayer,
            clock = clock,
            enableLiveTicker = false
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_hydratesOfflineScheduleSevenDayStripAndStaticQiblaImmediately() {
        val state = viewModel.uiState.value
        assertNotNull(state.todaySchedule)
        assertEquals(6, state.todaySchedule?.prayers?.size)
        assertEquals(7, state.weekDays.size)
        assertNotNull(state.qiblaTelemetry)
        assertEquals("Jakarta", state.location.cityName)
    }

    @Test
    fun selectDate_updatesDisplayedScheduleWithoutLosingTodayCountdown() = runTest(testDispatcher) {
        val originalTodayIso = viewModel.uiState.value.todaySchedule?.dateIso
        val tomorrow = viewModel.uiState.value.selectedDate.plus(1, DateTimeUnit.DAY)

        viewModel.onAction(ShalatUiAction.SelectDate(tomorrow))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(tomorrow.toString(), state.displayedSchedule?.dateIso)
        assertEquals(originalTodayIso, state.todaySchedule?.dateIso)
    }

    @Test
    fun togglePrayerCheckIn_incrementsAndDecrementsTodayCounter() = runTest(testDispatcher) {
        assertEquals(0, viewModel.uiState.value.checkedInCountToday)

        viewModel.onAction(ShalatUiAction.TogglePrayerCheckIn(PrayerType.FAJR))
        viewModel.onAction(ShalatUiAction.TogglePrayerCheckIn(PrayerType.DHUHR))
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.checkedInCountToday)

        viewModel.onAction(ShalatUiAction.TogglePrayerCheckIn(PrayerType.FAJR))
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.checkedInCountToday)
    }

    @Test
    fun compassLifecycle_unregistersSensorWhenInactiveAndSurfacesLowAccuracyCalibration() = runTest(testDispatcher) {
        viewModel.onAction(ShalatUiAction.SetCompassActive(true))
        advanceUntilIdle()
        assertEquals(1, compassProvider.activeCollectors)

        compassProvider.readingsFlow.emit(CompassReading(319f, 0.5f, SensorAccuracy.LOW))
        advanceUntilIdle()

        val telemetry = viewModel.uiState.value.qiblaTelemetry
        assertNotNull(telemetry)
        assertFalse(telemetry.isAligned)
        assertTrue(telemetry.accuracy.needsCalibration)

        viewModel.onAction(ShalatUiAction.SetCompassActive(false))
        advanceUntilIdle()
        assertEquals(0, compassProvider.activeCollectors)
    }

    @Test
    fun savePrayerPreferences_persistsUpdatesAndReschedulesAlarms() = runTest(testDispatcher) {
        viewModel.onAction(ShalatUiAction.OpenAlertSheet(PrayerType.ASR))
        viewModel.onAction(ShalatUiAction.ToggleMuadzinPreview(MuadzinReciter.MAKKAH))
        advanceUntilIdle()
        assertEquals(1, audioPlayer.playedUrls.size)

        viewModel.onAction(
            ShalatUiAction.SavePrayerPreferences(
                prayerType = PrayerType.ASR,
                config = PrayerAlertConfig(AlertType.GENTLE_CHIME, 15),
                selectedMuadzin = MuadzinReciter.MAKKAH
            )
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AlertType.GENTLE_CHIME, state.settings.alertFor(PrayerType.ASR).alertType)
        assertEquals(15, state.settings.alertFor(PrayerType.ASR).prePrayerMinutes)
        assertEquals(MuadzinReciter.MAKKAH, state.settings.selectedMuadzin)
        assertTrue(audioPlayer.stopCount >= 1)
        assertTrue(adhanScheduler.scheduleCallCount >= 1)
    }

    @Test
    fun selectManualCity_updatesLocationScheduleAndQiblaBearing() = runTest(testDispatcher) {
        val london = OfflineCityCatalog.search("London").first()
        viewModel.onAction(ShalatUiAction.SelectManualCity(london))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("London", state.location.cityName)
        assertEquals("ESE", state.qiblaTelemetry?.compassCardinal)
    }
}
