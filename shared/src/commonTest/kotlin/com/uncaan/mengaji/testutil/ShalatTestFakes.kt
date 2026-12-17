package com.uncaan.mengaji.testutil

import com.uncaan.mengaji.core.audio.AudioPlayer
import com.uncaan.mengaji.core.audio.AudioRepeatMode
import com.uncaan.mengaji.core.audio.AudioState
import com.uncaan.mengaji.core.audio.AudioTrack
import com.uncaan.mengaji.core.domain.model.AppResult
import com.uncaan.mengaji.feature.shalat.data.local.ShalatPreferencesStorage
import com.uncaan.mengaji.feature.shalat.data.model.PrayerCheckInHistoryDto
import com.uncaan.mengaji.feature.shalat.data.model.ShalatSettingsDto
import com.uncaan.mengaji.feature.shalat.data.model.UserLocationDto
import com.uncaan.mengaji.feature.shalat.data.notification.AdhanScheduler
import com.uncaan.mengaji.feature.shalat.data.sensor.CompassSensorProvider
import com.uncaan.mengaji.feature.shalat.data.sensor.LocationProvider
import com.uncaan.mengaji.feature.shalat.domain.model.CompassReading
import com.uncaan.mengaji.feature.shalat.domain.model.DailyPrayerSchedule
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Clock
import kotlin.time.Instant

class FixedTestClock(var currentEpochMillis: Long) : Clock {
    override fun now(): Instant = Instant.fromEpochMilliseconds(currentEpochMillis)
}

class FakeShalatPreferencesStorage : ShalatPreferencesStorage {
    var locationDto: UserLocationDto? = null
    var settingsDto: ShalatSettingsDto? = null
    var checkInHistoryDto: PrayerCheckInHistoryDto = PrayerCheckInHistoryDto()

    override fun getSavedLocation(): UserLocationDto? = locationDto
    override fun saveLocation(location: UserLocationDto) {
        locationDto = location
    }

    override fun getSettings(): ShalatSettingsDto? = settingsDto
    override fun saveSettings(settings: ShalatSettingsDto) {
        settingsDto = settings
    }

    override fun getCheckInHistory(): PrayerCheckInHistoryDto = checkInHistoryDto
    override fun saveCheckInHistory(history: PrayerCheckInHistoryDto) {
        checkInHistoryDto = history
    }

    override fun clear() {
        locationDto = null
        settingsDto = null
        checkInHistoryDto = PrayerCheckInHistoryDto()
    }
}

class FakeLocationProvider(
    var permissionGranted: Boolean = true,
    var nextResult: AppResult<UserLocation> = AppResult.Success(UserLocation.DEFAULT_JAKARTA)
) : LocationProvider {
    override fun hasLocationPermission(): Boolean = permissionGranted
    override suspend fun getCurrentLocation(): AppResult<UserLocation> = nextResult
}

class FakeCompassSensorProvider(
    var hardwareAvailable: Boolean = true
) : CompassSensorProvider {
    val readingsFlow = MutableSharedFlow<CompassReading>(replay = 1)
    var activeCollectors: Int = 0

    override fun isSensorAvailable(): Boolean = hardwareAvailable

    override fun observeCompass(latitude: Double, longitude: Double): Flow<CompassReading> {
        return kotlinx.coroutines.flow.flow {
            activeCollectors++
            try {
                readingsFlow.collect { emit(it) }
            } finally {
                activeCollectors--
            }
        }
    }
}

class FakeAdhanScheduler(
    var notificationPermitted: Boolean = true,
    var exactAlarmsPermitted: Boolean = true
) : AdhanScheduler {
    var scheduleCallCount: Int = 0
    var cancelCallCount: Int = 0
    var settingsOpenedCount: Int = 0
    var lastScheduledDays: List<DailyPrayerSchedule> = emptyList()
    var lastScheduledSettings: ShalatSettings? = null

    override suspend fun scheduleUpcomingPrayers(
        schedules: List<DailyPrayerSchedule>,
        settings: ShalatSettings
    ) {
        scheduleCallCount++
        lastScheduledDays = schedules
        lastScheduledSettings = settings
    }

    override suspend fun cancelAll() {
        cancelCallCount++
    }

    override fun canScheduleExactAlarms(): Boolean = exactAlarmsPermitted
    override fun hasNotificationPermission(): Boolean = notificationPermitted
    override fun openNotificationSettings() {
        settingsOpenedCount++
    }
}

class FakeShalatAudioPlayer : AudioPlayer {
    private val _audioState = MutableStateFlow(AudioState())
    override val audioState: StateFlow<AudioState> = _audioState.asStateFlow()

    val playedUrls = mutableListOf<String>()
    var stopCount: Int = 0

    override fun play(url: String) {
        playedUrls.add(url)
        _audioState.value = AudioState(currentUrl = url, isPlaying = true)
    }

    override fun playQueue(tracks: List<AudioTrack>, startIndex: Int) = Unit
    override fun pause() {
        _audioState.value = _audioState.value.copy(isPlaying = false)
    }

    override fun resume() {
        _audioState.value = _audioState.value.copy(isPlaying = true)
    }

    override fun stop() {
        stopCount++
        _audioState.value = AudioState()
    }

    override fun skipToNext() = Unit
    override fun skipToPrevious() = Unit
    override fun setPlaybackSpeed(speed: Float) = Unit
    override fun setRepeatMode(mode: AudioRepeatMode) = Unit
    override fun release() = stop()
}
