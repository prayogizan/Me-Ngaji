package com.uncaan.mengaji.feature.shalat.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Serializable DTO for persisting [com.uncaan.mengaji.feature.shalat.domain.model.UserLocation]
 * in platform-native local storage (`SharedPreferences` / `NSUserDefaults`).
 *
 * Strictly scoped to the data layer; map to domain via [com.uncaan.mengaji.feature.shalat.data.mapper.toDomain].
 *
 * @property latitude Geographic latitude in decimal degrees.
 * @property longitude Geographic longitude in decimal degrees.
 * @property cityName Human-readable city name.
 * @property countryName Full country name.
 * @property countryCode ISO 3166-1 alpha-2 country code.
 * @property timeZoneId IANA timezone ID.
 * @property timeZoneLabel Short timezone display label.
 * @property isManualSelection Whether the location was manually chosen from the offline city catalog.
 */
@Serializable
data class UserLocationDto(
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("cityName") val cityName: String,
    @SerialName("countryName") val countryName: String,
    @SerialName("countryCode") val countryCode: String,
    @SerialName("timeZoneId") val timeZoneId: String,
    @SerialName("timeZoneLabel") val timeZoneLabel: String,
    @SerialName("isManualSelection") val isManualSelection: Boolean = false
)

/**
 * Serializable DTO for a single prayer's alert configuration.
 *
 * @property alertTypeName Enum name of [com.uncaan.mengaji.feature.shalat.domain.model.AlertType].
 * @property prePrayerMinutes Lead time in minutes (`0`, `5`, `10`, `15`, `30`).
 */
@Serializable
data class PrayerAlertConfigDto(
    @SerialName("alertType") val alertTypeName: String,
    @SerialName("prePrayerMinutes") val prePrayerMinutes: Int = 10
)

/**
 * Serializable DTO for persisting [com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings].
 *
 * @property calculationMethodId Stored [com.uncaan.mengaji.feature.shalat.domain.model.CalculationMethod.id].
 * @property asrMethodName Stored enum name of [com.uncaan.mengaji.feature.shalat.domain.model.AsrMethod].
 * @property highLatitudeRuleName Stored enum name of [com.uncaan.mengaji.feature.shalat.domain.model.HighLatitudeRule].
 * @property hijriDayOffset Manual Hijri offset (`-2..+2`).
 * @property minuteOffsets Per-prayer manual minute offsets keyed by prayer enum name.
 * @property selectedMuadzinId Stored [com.uncaan.mengaji.feature.shalat.domain.model.MuadzinReciter.id].
 * @property prayerAlerts Per-prayer alert configs keyed by prayer enum name.
 * @property use24HourFormat Whether 24-hour clock format is enabled.
 */
@Serializable
data class ShalatSettingsDto(
    @SerialName("calculationMethodId") val calculationMethodId: String = "kemenag_ri",
    @SerialName("asrMethod") val asrMethodName: String = "SHAFI_STANDARD",
    @SerialName("highLatitudeRule") val highLatitudeRuleName: String = "ANGLE_BASED",
    @SerialName("hijriDayOffset") val hijriDayOffset: Int = 0,
    @SerialName("minuteOffsets") val minuteOffsets: Map<String, Int> = emptyMap(),
    @SerialName("selectedMuadzinId") val selectedMuadzinId: String = "mishary_alafasy",
    @SerialName("prayerAlerts") val prayerAlerts: Map<String, PrayerAlertConfigDto> = emptyMap(),
    @SerialName("use24HourFormat") val use24HourFormat: Boolean = true
)

/**
 * Serializable DTO storing daily prayer check-in history keyed by ISO-8601 date (`YYYY-MM-DD`).
 *
 * @property checkInsByDate Map from ISO date string to list of checked-in prayer enum names.
 */
@Serializable
data class PrayerCheckInHistoryDto(
    @SerialName("checkInsByDate") val checkInsByDate: Map<String, List<String>> = emptyMap()
)
