package com.uncaan.mengaji.feature.shalat.presentation

import com.uncaan.mengaji.feature.shalat.domain.model.DailyPrayerSchedule
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.model.QiblaTelemetry
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import kotlinx.datetime.LocalDate

/**
 * Active tab mode displayed on Compact viewports (`< 600.dp`) within the Shalat feature.
 */
enum class ShalatMode {
    /** Displays the Next Prayer Hero card, 7-day date strip, and daily prayer timeline. */
    PRAYER_TIMES,

    /** Displays the live True-North Qibla Direction Compass and geospatial trust card. */
    QIBLA_COMPASS
}

/**
 * Display mode within the Qibla Compass experience.
 */
enum class QiblaDisplayMode {
    /** Live magnetometer-driven rotating Islamic compass rose. */
    COMPASS,

    /** Static geodesic bearing line fallback for indoor interference or magnetometer-free devices. */
    MAP_LINE
}

/**
 * Immutable presentation model for a single day chip in the 7-day horizontal date strip.
 *
 * @property date Gregorian [LocalDate].
 * @property dayShortName Three-letter weekday abbreviation (e.g., `"Wed"`).
 * @property dayOfMonth Day number in the month (`1..31`).
 * @property isToday `true` when this chip represents the current calendar day.
 * @property isSelected `true` when this chip is the actively inspected schedule date.
 */
data class DateStripDay(
    val date: LocalDate,
    val dayShortName: String,
    val dayOfMonth: Int,
    val isToday: Boolean,
    val isSelected: Boolean
)

/**
 * Immutable state snapshot for the Daily Shalat Schedule & Qibla Compass feature.
 *
 * Emitted by [ShalatViewModel] through `StateFlow<ShalatUiState>` following Unidirectional Data Flow.
 *
 * @property selectedMode Active compact viewport mode ([ShalatMode.PRAYER_TIMES] or [ShalatMode.QIBLA_COMPASS]).
 * @property location Active geographic [UserLocation] (cached, GPS, or manual city).
 * @property selectedDate Currently inspected Gregorian date in the 7-day strip.
 * @property weekDays Ordered 7-day strip entries surrounding the active week.
 * @property todaySchedule Always-live schedule for today keeping the Hero countdown active across date inspection.
 * @property displayedSchedule Schedule for [selectedDate] rendered in the timeline list.
 * @property countdownFormatted Live `HH:MM:SS` countdown string to `todaySchedule.nextPrayer`.
 * @property nextPrayerRelativeLabel Compact relative time label for the active `NEXT` prayer row (e.g., `"Starts in 1h 18m"`).
 * @property checkedInCountToday Number of obligatory prayers checked in today (`0..5`).
 * @property qiblaTelemetry Latest Qibla bearing, distance, and live compass heading telemetry.
 * @property qiblaDisplayMode Active Qibla visualization mode ([QiblaDisplayMode.COMPASS] or [QiblaDisplayMode.MAP_LINE]).
 * @property isCompassHardwareAvailable Whether the device exposes magnetometer hardware.
 * @property showCalibrationGuide Whether the interactive figure-8 calibration guide dialog is visible.
 * @property settings Persisted [ShalatSettings] (calculation method, Fiqh, Muadzin, per-prayer alerts).
 * @property activeAlertSheetPrayer Non-null when [com.uncaan.mengaji.feature.shalat.presentation.component.AdhanPreferencesBottomSheet] is open for a prayer.
 * @property showCalculationPickerSheet Non-null/`true` when the Calculation & Fiqh Standard picker sheet is open.
 * @property showLocationPickerSheet `true` when the offline city/GPS location picker sheet is open.
 * @property locationSearchQuery Current filter query inside the location picker sheet.
 * @property filteredCities Offline city catalog results matching [locationSearchQuery].
 * @property isRefreshingLocation `true` while an explicit GPS fix request is in flight.
 * @property isPreviewAudioPlaying `true` while a Muadzin preview track is playing via `AudioPlayer`.
 * @property locationPermissionDenied `true` when GPS refresh failed due to missing OS permission.
 * @property notificationPermissionRationale Non-null prayer when prompting OS notification permission rationale.
 * @property userMessage Optional transient feedback message displayed via Snackbar.
 */
data class ShalatUiState(
    val selectedMode: ShalatMode = ShalatMode.PRAYER_TIMES,
    val location: UserLocation = UserLocation.DEFAULT_JAKARTA,
    val selectedDate: LocalDate = LocalDate(2026, 12, 16),
    val weekDays: List<DateStripDay> = emptyList(),
    val todaySchedule: DailyPrayerSchedule? = null,
    val displayedSchedule: DailyPrayerSchedule? = null,
    val countdownFormatted: String = "00:00:00",
    val nextPrayerRelativeLabel: String = "",
    val checkedInCountToday: Int = 0,
    val qiblaTelemetry: QiblaTelemetry? = null,
    val qiblaDisplayMode: QiblaDisplayMode = QiblaDisplayMode.COMPASS,
    val isCompassHardwareAvailable: Boolean = true,
    val showCalibrationGuide: Boolean = false,
    val settings: ShalatSettings = ShalatSettings(),
    val activeAlertSheetPrayer: PrayerType? = null,
    val showCalculationPickerSheet: Boolean = false,
    val showLocationPickerSheet: Boolean = false,
    val locationSearchQuery: String = "",
    val filteredCities: List<UserLocation> = emptyList(),
    val isRefreshingLocation: Boolean = false,
    val isPreviewAudioPlaying: Boolean = false,
    val locationPermissionDenied: Boolean = false,
    val notificationPermissionRationale: PrayerType? = null,
    val userMessage: String? = null
)
