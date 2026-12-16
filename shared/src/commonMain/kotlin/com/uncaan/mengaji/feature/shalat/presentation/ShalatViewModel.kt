package com.uncaan.mengaji.feature.shalat.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uncaan.mengaji.core.audio.AudioPlayer
import com.uncaan.mengaji.core.domain.model.AppResult
import com.uncaan.mengaji.feature.shalat.domain.model.AsrMethod
import com.uncaan.mengaji.feature.shalat.domain.model.CalculationMethod
import com.uncaan.mengaji.feature.shalat.domain.model.HighLatitudeRule
import com.uncaan.mengaji.feature.shalat.domain.model.MuadzinReciter
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerAlertConfig
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.model.SensorAccuracy
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import com.uncaan.mengaji.feature.shalat.domain.repository.ShalatRepository
import com.uncaan.mengaji.feature.shalat.domain.usecase.GetDailyScheduleUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.ObserveQiblaCompassUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.ResolveLocationUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.TogglePrayerCheckInUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.UpdateAdhanPreferenceUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * ViewModel orchestrating the Daily Shalat Schedule, live 1-second prayer countdown,
 * True-North Qibla Compass stream, customizable Adhan preferences, and offline city selection.
 *
 * Adheres strictly to Unidirectional Data Flow (UDF): exposes an immutable [uiState]
 * `StateFlow<ShalatUiState>` and processes all intents through [onAction].
 *
 * @param repository [ShalatRepository] providing settings observation and hardware checks.
 * @param getDailyScheduleUseCase Use case computing offline prayer timetables.
 * @param observeQiblaCompassUseCase Use case streaming low-pass smoothed Qibla telemetry.
 * @param updateAdhanPreferenceUseCase Use case validating and saving preferences + alarms.
 * @param togglePrayerCheckInUseCase Use case toggling daily fard prayer check-ins.
 * @param resolveLocationUseCase Use case resolving GPS coordinates and searching offline cities.
 * @param audioPlayer Shared [AudioPlayer] reused for inline Muadzin audio previews.
 * @param clock Injectable [Clock] for deterministic countdown and unit testing.
 * @param enableLiveTicker Set to `false` in unit tests that do not want an infinite 1s loop.
 */
class ShalatViewModel(
    private val repository: ShalatRepository,
    private val getDailyScheduleUseCase: GetDailyScheduleUseCase,
    private val observeQiblaCompassUseCase: ObserveQiblaCompassUseCase,
    private val updateAdhanPreferenceUseCase: UpdateAdhanPreferenceUseCase,
    private val togglePrayerCheckInUseCase: TogglePrayerCheckInUseCase,
    private val resolveLocationUseCase: ResolveLocationUseCase,
    private val audioPlayer: AudioPlayer,
    private val clock: Clock = Clock.System,
    private val enableLiveTicker: Boolean = true
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShalatUiState())

    /** Immutable stream of [ShalatUiState] observed by Compose UI. */
    val uiState: StateFlow<ShalatUiState> = _uiState.asStateFlow()

    private var compassJob: Job? = null
    private var tickerJob: Job? = null
    private var isCompassRequested: Boolean = false
    private var previewingReciterId: String? = null

    init {
        initializeOfflineImmediately()
        observeSettingsChanges()
        observeAudioPreviewState()
        if (enableLiveTicker) {
            startCountdownTicker()
        }
    }

    /**
     * Central UDF action dispatcher for all user and lifecycle intents.
     *
     * @param action The [ShalatUiAction] to process.
     */
    fun onAction(action: ShalatUiAction) {
        when (action) {
            is ShalatUiAction.SelectMode -> {
                _uiState.update { it.copy(selectedMode = action.mode) }
            }
            is ShalatUiAction.SelectDate -> selectDate(action.date)
            is ShalatUiAction.ShiftWeek -> shiftWeek(action.deltaDays)
            is ShalatUiAction.TogglePrayerCheckIn -> toggleCheckIn(action.prayerType)
            is ShalatUiAction.OpenAlertSheet -> openAlertSheet(action.prayerType)
            ShalatUiAction.DismissAlertSheet -> dismissAlertSheet()
            is ShalatUiAction.SavePrayerPreferences -> savePrayerPreferences(
                prayerType = action.prayerType,
                config = action.config,
                selectedMuadzin = action.selectedMuadzin
            )
            is ShalatUiAction.ToggleMuadzinPreview -> toggleMuadzinPreview(action.reciter)
            ShalatUiAction.OpenCalculationPicker -> {
                _uiState.update { it.copy(showCalculationPickerSheet = true) }
            }
            ShalatUiAction.DismissCalculationPicker -> {
                _uiState.update { it.copy(showCalculationPickerSheet = false) }
            }
            is ShalatUiAction.UpdateCalculationSettings -> updateCalculationSettings(
                method = action.method,
                asrMethod = action.asrMethod,
                highLatitudeRule = action.highLatitudeRule,
                hijriDayOffset = action.hijriDayOffset
            )
            ShalatUiAction.OpenLocationPicker -> {
                _uiState.update {
                    it.copy(
                        showLocationPickerSheet = true,
                        locationSearchQuery = "",
                        filteredCities = resolveLocationUseCase.searchOfflineCities("")
                    )
                }
            }
            ShalatUiAction.DismissLocationPicker -> {
                _uiState.update { it.copy(showLocationPickerSheet = false) }
            }
            is ShalatUiAction.SearchCity -> {
                _uiState.update {
                    it.copy(
                        locationSearchQuery = action.query,
                        filteredCities = resolveLocationUseCase.searchOfflineCities(action.query)
                    )
                }
            }
            is ShalatUiAction.SelectManualCity -> selectManualCity(action.location)
            ShalatUiAction.RefreshGpsLocation -> refreshGpsLocation()
            is ShalatUiAction.SelectQiblaDisplayMode -> {
                _uiState.update { it.copy(qiblaDisplayMode = action.mode) }
            }
            is ShalatUiAction.SetCompassActive -> handleCompassLifecycle(action.active)
            is ShalatUiAction.SetCalibrationGuideVisible -> {
                _uiState.update { it.copy(showCalibrationGuide = action.visible) }
            }
            ShalatUiAction.DismissNotificationRationale -> {
                _uiState.update { it.copy(notificationPermissionRationale = null) }
            }
            ShalatUiAction.OpenSystemNotificationSettings -> {
                repository.openNotificationSettings()
                _uiState.update { it.copy(notificationPermissionRationale = null) }
            }
            ShalatUiAction.UserMessageShown -> {
                _uiState.update { it.copy(userMessage = null) }
            }
        }
    }

    /**
     * Immediately hydrates the schedule, 7-day strip, and static Qibla snapshot synchronously
     * from cached/default location so cold-to-render completes in `< 200ms` 100% offline.
     */
    private fun initializeOfflineImmediately() {
        val location = repository.getCachedOrDefaultLocation()
        val nowInstant = clock.now()
        val nowMillis = nowInstant.toEpochMilliseconds()
        val today = currentLocalDate(location, nowInstant)
        val hasHardware = repository.isCompassHardwareAvailable()
        val staticQibla = observeQiblaCompassUseCase.staticSnapshot(
            location = location,
            accuracy = if (hasHardware) SensorAccuracy.HIGH else SensorAccuracy.UNAVAILABLE
        )

        val todaySchedule = getDailyScheduleUseCase(today, location, nowMillis)
        val checkedInCount = todaySchedule.prayers.count { it.type.isFard && it.isCheckedIn }
        val (countdown, relative) = formatCountdownLabels(todaySchedule.nextPrayer?.timeEpochMillis, nowMillis)

        _uiState.value = ShalatUiState(
            location = location,
            selectedDate = today,
            weekDays = buildWeekDays(anchorDate = today, today = today, selected = today),
            todaySchedule = todaySchedule,
            displayedSchedule = todaySchedule,
            countdownFormatted = countdown,
            nextPrayerRelativeLabel = relative,
            checkedInCountToday = checkedInCount,
            qiblaTelemetry = staticQibla,
            qiblaDisplayMode = if (hasHardware) QiblaDisplayMode.COMPASS else QiblaDisplayMode.MAP_LINE,
            isCompassHardwareAvailable = hasHardware,
            settings = repository.observeSettings().value,
            filteredCities = resolveLocationUseCase.searchOfflineCities("")
        )
    }

    private fun observeSettingsChanges() {
        viewModelScope.launch {
            repository.observeSettings().collect { updatedSettings ->
                _uiState.update { it.copy(settings = updatedSettings) }
                recomputeSchedules()
            }
        }
    }

    private fun observeAudioPreviewState() {
        viewModelScope.launch {
            audioPlayer.audioState.collect { audioState ->
                if (!audioState.isPlaying && !audioState.isBuffering) {
                    previewingReciterId = null
                    _uiState.update { it.copy(isPreviewAudioPlaying = false) }
                } else if (previewingReciterId != null) {
                    _uiState.update { it.copy(isPreviewAudioPlaying = true) }
                }
            }
        }
    }

    private fun startCountdownTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                recomputeSchedules()
            }
        }
    }

    /**
     * Recomputes today's active schedule, countdown, and the currently selected date's schedule.
     * Exposed internally so deterministic unit tests can advance clock ticks cleanly.
     */
    internal fun recomputeSchedules() {
        val state = _uiState.value
        val nowInstant = clock.now()
        val nowMillis = nowInstant.toEpochMilliseconds()
        val today = currentLocalDate(state.location, nowInstant)

        val todaySchedule = getDailyScheduleUseCase(today, state.location, nowMillis)
        val displayedSchedule = if (state.selectedDate == today) {
            todaySchedule
        } else {
            getDailyScheduleUseCase(state.selectedDate, state.location, nowMillis)
        }

        val checkedInToday = todaySchedule.prayers.count { it.type.isFard && it.isCheckedIn }
        val (countdown, relative) = formatCountdownLabels(todaySchedule.nextPrayer?.timeEpochMillis, nowMillis)

        _uiState.update { current ->
            current.copy(
                todaySchedule = todaySchedule,
                displayedSchedule = displayedSchedule,
                countdownFormatted = countdown,
                nextPrayerRelativeLabel = relative,
                checkedInCountToday = checkedInToday,
                weekDays = buildWeekDays(
                    anchorDate = current.selectedDate,
                    today = today,
                    selected = current.selectedDate
                )
            )
        }
    }

    private fun selectDate(date: LocalDate) {
        _uiState.update { it.copy(selectedDate = date) }
        recomputeSchedules()
    }

    private fun shiftWeek(deltaDays: Int) {
        val nextSelected = _uiState.value.selectedDate.plus(deltaDays, DateTimeUnit.DAY)
        selectDate(nextSelected)
    }

    private fun toggleCheckIn(prayerType: PrayerType) {
        viewModelScope.launch {
            val dateIso = _uiState.value.selectedDate.toString()
            when (val result = togglePrayerCheckInUseCase(dateIso, prayerType)) {
                is AppResult.Success -> recomputeSchedules()
                is AppResult.Error -> {
                    _uiState.update { it.copy(userMessage = result.message ?: "Unable to update check-in") }
                }
                AppResult.Loading -> Unit
            }
        }
    }

    private fun openAlertSheet(prayerType: PrayerType) {
        if (!repository.hasNotificationPermission()) {
            _uiState.update {
                it.copy(
                    activeAlertSheetPrayer = prayerType,
                    notificationPermissionRationale = prayerType
                )
            }
        } else {
            _uiState.update { it.copy(activeAlertSheetPrayer = prayerType) }
        }
    }

    private fun dismissAlertSheet() {
        stopPreviewAudioIfActive()
        _uiState.update { it.copy(activeAlertSheetPrayer = null) }
    }

    private fun savePrayerPreferences(
        prayerType: PrayerType,
        config: PrayerAlertConfig,
        selectedMuadzin: MuadzinReciter
    ) {
        stopPreviewAudioIfActive()
        viewModelScope.launch {
            val current = _uiState.value.settings
            val updatedAlerts = current.prayerAlerts.toMutableMap().apply {
                put(prayerType, config)
            }
            val updated = current.copy(
                selectedMuadzin = selectedMuadzin,
                prayerAlerts = updatedAlerts
            )
            when (val result = updateAdhanPreferenceUseCase(updated)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            activeAlertSheetPrayer = null,
                            userMessage = "${prayerType.displayName} alert saved (${config.alertType.displayName})"
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(userMessage = result.message ?: "Invalid preference values")
                    }
                }
                AppResult.Loading -> Unit
            }
        }
    }

    private fun toggleMuadzinPreview(reciter: MuadzinReciter) {
        if (previewingReciterId == reciter.id && _uiState.value.isPreviewAudioPlaying) {
            stopPreviewAudioIfActive()
        } else {
            previewingReciterId = reciter.id
            audioPlayer.play(reciter.previewAudioUrl)
            _uiState.update { it.copy(isPreviewAudioPlaying = true) }
        }
    }

    private fun stopPreviewAudioIfActive() {
        if (previewingReciterId != null) {
            previewingReciterId = null
            audioPlayer.stop()
            _uiState.update { it.copy(isPreviewAudioPlaying = false) }
        }
    }

    private fun updateCalculationSettings(
        method: CalculationMethod,
        asrMethod: AsrMethod,
        highLatitudeRule: HighLatitudeRule,
        hijriDayOffset: Int
    ) {
        viewModelScope.launch {
            val updated = _uiState.value.settings.copy(
                calculationMethod = method,
                asrMethod = asrMethod,
                highLatitudeRule = highLatitudeRule,
                hijriDayOffset = hijriDayOffset
            )
            when (val result = updateAdhanPreferenceUseCase(updated)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            showCalculationPickerSheet = false,
                            userMessage = "Calculation updated to ${method.displayName}"
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(userMessage = result.message ?: "Invalid calculation settings") }
                }
                AppResult.Loading -> Unit
            }
        }
    }

    private fun selectManualCity(location: UserLocation) {
        viewModelScope.launch {
            resolveLocationUseCase.selectManualCity(location)
            applyNewLocation(location, permissionDenied = false)
            _uiState.update {
                it.copy(
                    showLocationPickerSheet = false,
                    userMessage = "Location set to ${location.fullLabel}"
                )
            }
        }
    }

    private fun refreshGpsLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingLocation = true) }
            when (val result = resolveLocationUseCase(forceRefreshGps = true)) {
                is AppResult.Success -> {
                    applyNewLocation(result.data, permissionDenied = false)
                    _uiState.update {
                        it.copy(
                            isRefreshingLocation = false,
                            showLocationPickerSheet = false,
                            userMessage = "GPS updated: ${result.data.fullLabel}"
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isRefreshingLocation = false,
                            locationPermissionDenied = true,
                            userMessage = result.message ?: "GPS unavailable. Choose a city manually."
                        )
                    }
                }
                AppResult.Loading -> Unit
            }
        }
    }

    private fun applyNewLocation(location: UserLocation, permissionDenied: Boolean) {
        val hasHardware = repository.isCompassHardwareAvailable()
        val updatedStaticQibla = observeQiblaCompassUseCase.staticSnapshot(
            location = location,
            accuracy = _uiState.value.qiblaTelemetry?.accuracy
                ?: if (hasHardware) SensorAccuracy.HIGH else SensorAccuracy.UNAVAILABLE
        )
        _uiState.update {
            it.copy(
                location = location,
                qiblaTelemetry = updatedStaticQibla,
                locationPermissionDenied = permissionDenied
            )
        }
        recomputeSchedules()
        if (isCompassRequested) {
            restartCompassCollection(location)
        }
    }

    private fun handleCompassLifecycle(active: Boolean) {
        isCompassRequested = active
        if (!active) {
            compassJob?.cancel()
            compassJob = null
            return
        }
        if (!repository.isCompassHardwareAvailable()) {
            _uiState.update {
                it.copy(
                    isCompassHardwareAvailable = false,
                    qiblaDisplayMode = QiblaDisplayMode.MAP_LINE
                )
            }
            return
        }
        restartCompassCollection(_uiState.value.location)
    }

    private fun restartCompassCollection(location: UserLocation) {
        compassJob?.cancel()
        compassJob = viewModelScope.launch {
            observeQiblaCompassUseCase(location).collect { telemetry ->
                _uiState.update { current ->
                    current.copy(
                        qiblaTelemetry = telemetry,
                        isCompassHardwareAvailable = telemetry.accuracy != SensorAccuracy.UNAVAILABLE,
                        qiblaDisplayMode = if (telemetry.accuracy == SensorAccuracy.UNAVAILABLE) {
                            QiblaDisplayMode.MAP_LINE
                        } else {
                            current.qiblaDisplayMode
                        }
                    )
                }
            }
        }
    }

    private fun currentLocalDate(location: UserLocation, instant: kotlin.time.Instant): LocalDate {
        val tz = try {
            TimeZone.of(location.timeZoneId)
        } catch (_: Throwable) {
            TimeZone.currentSystemDefault()
        }
        return instant.toLocalDateTime(tz).date
    }

    private fun buildWeekDays(
        anchorDate: LocalDate,
        today: LocalDate,
        selected: LocalDate
    ): List<DateStripDay> {
        // Start week on Sunday matching Figma Screen 01 (Sun..Sat)
        val daysSinceSunday = if (anchorDate.dayOfWeek == DayOfWeek.SUNDAY) {
            0
        } else {
            anchorDate.dayOfWeek.ordinal + 1
        }
        val sunday = anchorDate.minus(daysSinceSunday, DateTimeUnit.DAY)
        return (0 until 7).map { offset ->
            val day = sunday.plus(offset, DateTimeUnit.DAY)
            DateStripDay(
                date = day,
                dayShortName = WEEKDAY_LABELS[day.dayOfWeek.ordinal],
                dayOfMonth = day.dayOfMonth,
                isToday = day == today,
                isSelected = day == selected
            )
        }
    }

    private fun formatCountdownLabels(
        nextPrayerEpochMillis: Long?,
        nowEpochMillis: Long
    ): Pair<String, String> {
        if (nextPrayerEpochMillis == null) return "00:00:00" to ""
        val remainingSeconds = ((nextPrayerEpochMillis - nowEpochMillis) / 1000L).coerceAtLeast(0L)
        val hours = remainingSeconds / 3600L
        val minutes = (remainingSeconds % 3600L) / 60L
        val seconds = remainingSeconds % 60L

        val hms = "${hours.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
        val relative = when {
            hours > 0L -> "Starts in ${hours}h ${minutes}m"
            minutes > 0L -> "Starts in ${minutes}m"
            else -> "Starting now"
        }
        return hms to relative
    }

    override fun onCleared() {
        compassJob?.cancel()
        tickerJob?.cancel()
        stopPreviewAudioIfActive()
        super.onCleared()
    }

    private companion object {
        private val WEEKDAY_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    }
}
