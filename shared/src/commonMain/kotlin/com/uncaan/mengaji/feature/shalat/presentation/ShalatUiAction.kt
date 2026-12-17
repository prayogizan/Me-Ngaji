package com.uncaan.mengaji.feature.shalat.presentation

import com.uncaan.mengaji.feature.shalat.domain.model.AsrMethod
import com.uncaan.mengaji.feature.shalat.domain.model.CalculationMethod
import com.uncaan.mengaji.feature.shalat.domain.model.HighLatitudeRule
import com.uncaan.mengaji.feature.shalat.domain.model.MuadzinReciter
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerAlertConfig
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import kotlinx.datetime.LocalDate

/**
 * Sealed hierarchy of user and lifecycle actions processed by [ShalatViewModel.onAction].
 *
 * @see ShalatViewModel.onAction
 */
sealed interface ShalatUiAction {

    /**
     * Switches between [ShalatMode.PRAYER_TIMES] and [ShalatMode.QIBLA_COMPASS] on Compact screens.
     *
     * @property mode Target [ShalatMode].
     */
    data class SelectMode(val mode: ShalatMode) : ShalatUiAction

    /**
     * Selects a specific day from the 7-day horizontal date strip.
     *
     * @property date Selected Gregorian [LocalDate].
     */
    data class SelectDate(val date: LocalDate) : ShalatUiAction

    /**
     * Shifts the 7-day strip backward or forward by [deltaDays] (typically `-7` or `+7`).
     *
     * @property deltaDays Signed day offset.
     */
    data class ShiftWeek(val deltaDays: Int) : ShalatUiAction

    /**
     * Toggles the daily prayed check-in status for a fard [prayerType] on the displayed date.
     *
     * @property prayerType Target prayer.
     */
    data class TogglePrayerCheckIn(val prayerType: PrayerType) : ShalatUiAction

    /**
     * Opens the customizable Adhan preferences bottom sheet for [prayerType].
     *
     * @property prayerType Prayer whose alert configuration is being edited.
     */
    data class OpenAlertSheet(val prayerType: PrayerType) : ShalatUiAction

    /** Dismisses the Adhan preferences bottom sheet and stops any active Muadzin preview audio. */
    data object DismissAlertSheet : ShalatUiAction

    /**
     * Saves updated alert configuration for [prayerType] and reschedules native alerts.
     *
     * @property prayerType Target prayer.
     * @property config Updated [PrayerAlertConfig].
     * @property selectedMuadzin Selected [MuadzinReciter].
     */
    data class SavePrayerPreferences(
        val prayerType: PrayerType,
        val config: PrayerAlertConfig,
        val selectedMuadzin: MuadzinReciter
    ) : ShalatUiAction

    /**
     * Toggles inline Muadzin audio preview playback via `AudioPlayer`.
     *
     * @property reciter Target [MuadzinReciter] to preview.
     */
    data class ToggleMuadzinPreview(val reciter: MuadzinReciter) : ShalatUiAction

    /** Opens the Calculation & Fiqh Standard picker bottom sheet. */
    data object OpenCalculationPicker : ShalatUiAction

    /** Dismisses the Calculation & Fiqh Standard picker bottom sheet. */
    data object DismissCalculationPicker : ShalatUiAction

    /**
     * Persists updated calculation convention, Asr juristic rule, high-latitude rule,
     * and Hijri sighting offset.
     *
     * @property method Selected [CalculationMethod].
     * @property asrMethod Selected [AsrMethod].
     * @property highLatitudeRule Selected [HighLatitudeRule].
     * @property hijriDayOffset Lunar offset in `-2..+2`.
     */
    data class UpdateCalculationSettings(
        val method: CalculationMethod,
        val asrMethod: AsrMethod,
        val highLatitudeRule: HighLatitudeRule,
        val hijriDayOffset: Int
    ) : ShalatUiAction

    /** Opens the Location & Offline City Picker bottom sheet. */
    data object OpenLocationPicker : ShalatUiAction

    /** Dismisses the Location Picker bottom sheet. */
    data object DismissLocationPicker : ShalatUiAction

    /**
     * Filters the offline city catalog by [query].
     *
     * @property query Search string.
     */
    data class SearchCity(val query: String) : ShalatUiAction

    /**
     * Selects a manual city from the offline catalog and recomputes schedules & Qibla.
     *
     * @property location Chosen [UserLocation].
     */
    data class SelectManualCity(val location: UserLocation) : ShalatUiAction

    /** Requests a fresh GPS coordinate fix from the platform [LocationProvider]. */
    data object RefreshGpsLocation : ShalatUiAction

    /**
     * Switches between live [QiblaDisplayMode.COMPASS] and [QiblaDisplayMode.MAP_LINE] fallback.
     *
     * @property mode Target [QiblaDisplayMode].
     */
    data class SelectQiblaDisplayMode(val mode: QiblaDisplayMode) : ShalatUiAction

    /**
     * Lifecycle hook enabling or disabling magnetometer observation for zero idle battery drain.
     *
     * @property active `true` when Qibla compass is visible and resumed; `false` when hidden/paused.
     */
    data class SetCompassActive(val active: Boolean) : ShalatUiAction

    /**
     * Shows or hides the figure-8 calibration guide dialog.
     *
     * @property visible `true` to open; `false` to dismiss.
     */
    data class SetCalibrationGuideVisible(val visible: Boolean) : ShalatUiAction

    /** Dismisses the contextual notification permission rationale dialog. */
    data object DismissNotificationRationale : ShalatUiAction

    /** Opens OS notification settings for permission remediation. */
    data object OpenSystemNotificationSettings : ShalatUiAction

    /** Clears the transient [ShalatUiState.userMessage] after Snackbar dismissal. */
    data object UserMessageShown : ShalatUiAction
}
