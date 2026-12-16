package com.uncaan.mengaji.feature.shalat.data.mapper

import com.uncaan.mengaji.feature.shalat.data.model.PrayerAlertConfigDto
import com.uncaan.mengaji.feature.shalat.data.model.ShalatSettingsDto
import com.uncaan.mengaji.feature.shalat.data.model.UserLocationDto
import com.uncaan.mengaji.feature.shalat.domain.model.AlertType
import com.uncaan.mengaji.feature.shalat.domain.model.AsrMethod
import com.uncaan.mengaji.feature.shalat.domain.model.CalculationMethod
import com.uncaan.mengaji.feature.shalat.domain.model.HighLatitudeRule
import com.uncaan.mengaji.feature.shalat.domain.model.MuadzinReciter
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerAlertConfig
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation

/**
 * Maps a persisted [UserLocationDto] to a pure domain [UserLocation].
 *
 * @receiver Stored [UserLocationDto].
 * @return Domain [UserLocation].
 */
fun UserLocationDto.toDomain(): UserLocation = UserLocation(
    latitude = latitude,
    longitude = longitude,
    cityName = cityName,
    countryName = countryName,
    countryCode = countryCode,
    timeZoneId = timeZoneId,
    timeZoneLabel = timeZoneLabel,
    isManualSelection = isManualSelection
)

/**
 * Maps a domain [UserLocation] to a serializable [UserLocationDto].
 *
 * @receiver Domain [UserLocation].
 * @return Serializable [UserLocationDto].
 */
fun UserLocation.toDto(): UserLocationDto = UserLocationDto(
    latitude = latitude,
    longitude = longitude,
    cityName = cityName,
    countryName = countryName,
    countryCode = countryCode,
    timeZoneId = timeZoneId,
    timeZoneLabel = timeZoneLabel,
    isManualSelection = isManualSelection
)

/**
 * Maps a persisted [PrayerAlertConfigDto] to a domain [PrayerAlertConfig].
 *
 * Gracefully falls back to [AlertType.FULL_ADHAN] if the stored enum name is unrecognized.
 *
 * @receiver Stored [PrayerAlertConfigDto].
 * @return Domain [PrayerAlertConfig].
 */
fun PrayerAlertConfigDto.toDomain(): PrayerAlertConfig = PrayerAlertConfig(
    alertType = AlertType.entries.firstOrNull { it.name == alertTypeName } ?: AlertType.FULL_ADHAN,
    prePrayerMinutes = if (prePrayerMinutes in PrayerAlertConfig.ALLOWED_PRE_PRAYER_MINUTES) {
        prePrayerMinutes
    } else {
        10
    }
)

/**
 * Maps a domain [PrayerAlertConfig] to a serializable [PrayerAlertConfigDto].
 *
 * @receiver Domain [PrayerAlertConfig].
 * @return Serializable [PrayerAlertConfigDto].
 */
fun PrayerAlertConfig.toDto(): PrayerAlertConfigDto = PrayerAlertConfigDto(
    alertTypeName = alertType.name,
    prePrayerMinutes = prePrayerMinutes
)

/**
 * Maps a persisted [ShalatSettingsDto] to a domain [ShalatSettings].
 *
 * Merges stored per-prayer alerts over [ShalatSettings.defaultPrayerAlerts] so newly added
 * keys always receive valid defaults.
 *
 * @receiver Stored [ShalatSettingsDto].
 * @return Domain [ShalatSettings].
 */
fun ShalatSettingsDto.toDomain(): ShalatSettings {
    val parsedOffsets = minuteOffsets.mapNotNull { (key, value) ->
        PrayerType.entries.firstOrNull { it.name == key }?.let { it to value.coerceIn(-10, 10) }
    }.toMap()

    val parsedAlerts = ShalatSettings.defaultPrayerAlerts().toMutableMap()
    prayerAlerts.forEach { (key, dto) ->
        PrayerType.entries.firstOrNull { it.name == key }?.let { type ->
            parsedAlerts[type] = dto.toDomain()
        }
    }

    return ShalatSettings(
        calculationMethod = CalculationMethod.fromId(calculationMethodId),
        asrMethod = AsrMethod.entries.firstOrNull { it.name == asrMethodName } ?: AsrMethod.SHAFI_STANDARD,
        highLatitudeRule = HighLatitudeRule.entries.firstOrNull { it.name == highLatitudeRuleName }
            ?: HighLatitudeRule.ANGLE_BASED,
        hijriDayOffset = hijriDayOffset.coerceIn(-2, 2),
        minuteOffsets = parsedOffsets,
        selectedMuadzin = MuadzinReciter.fromId(selectedMuadzinId),
        prayerAlerts = parsedAlerts,
        use24HourFormat = use24HourFormat
    )
}

/**
 * Maps domain [ShalatSettings] to a serializable [ShalatSettingsDto].
 *
 * @receiver Domain [ShalatSettings].
 * @return Serializable [ShalatSettingsDto].
 */
fun ShalatSettings.toDto(): ShalatSettingsDto = ShalatSettingsDto(
    calculationMethodId = calculationMethod.id,
    asrMethodName = asrMethod.name,
    highLatitudeRuleName = highLatitudeRule.name,
    hijriDayOffset = hijriDayOffset,
    minuteOffsets = minuteOffsets.mapKeys { it.key.name },
    selectedMuadzinId = selectedMuadzin.id,
    prayerAlerts = prayerAlerts.mapKeys { it.key.name }.mapValues { it.value.toDto() },
    use24HourFormat = use24HourFormat
)
