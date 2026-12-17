package com.uncaan.mengaji.feature.shalat.domain.model

/**
 * Represents a single computed prayer or solar entry within a day's schedule.
 *
 * @property type The [PrayerType] (Fajr, Sunrise, Dhuhr, Asr, Maghrib, or Isha).
 * @property timeEpochMillis Exact scheduled instant in UTC epoch milliseconds.
 * @property formattedTime Display string formatted in the location's local timezone (e.g., `"15:24"`).
 * @property isPassed `true` when the scheduled instant is earlier than the current reference time.
 * @property isNext `true` when this entry is the immediate upcoming obligatory prayer.
 * @property isCheckedIn `true` when the user has marked this fard prayer as prayed today.
 * @property alertConfig Active [PrayerAlertConfig] for this prayer.
 */
data class PrayerTimeEntry(
    val type: PrayerType,
    val timeEpochMillis: Long,
    val formattedTime: String,
    val isPassed: Boolean,
    val isNext: Boolean,
    val isCheckedIn: Boolean,
    val alertConfig: PrayerAlertConfig
)

/**
 * Complete computed prayer timetable for a single calendar date and geographic location.
 *
 * @property dateIso Calendar date in ISO-8601 format (`YYYY-MM-DD`).
 * @property gregorianLabel Short formatted Gregorian label (e.g., `"Wed, 16 Dec"`).
 * @property hijriDate Corresponding lunar [HijriDate].
 * @property location Geographic [UserLocation] used for calculation.
 * @property prayers Ordered list of all 6 entries (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha).
 * @property nextPrayer The upcoming obligatory prayer (may belong to the next calendar day if after Isha).
 * @property previousPrayer The most recently passed obligatory prayer anchoring the elapsed progress bar.
 * @property elapsedWindowFraction Normalized progress `[0f..1f]` elapsed between [previousPrayer] and [nextPrayer].
 */
data class DailyPrayerSchedule(
    val dateIso: String,
    val gregorianLabel: String,
    val hijriDate: HijriDate,
    val location: UserLocation,
    val prayers: List<PrayerTimeEntry>,
    val nextPrayer: PrayerTimeEntry?,
    val previousPrayer: PrayerTimeEntry?,
    val elapsedWindowFraction: Float
)

/**
 * Magnetometer calibration quality reported by the platform compass sensor.
 *
 * @property label User-facing accuracy status string.
 */
enum class SensorAccuracy(val label: String) {
    /** High precision magnetometer reading; reliable for Qibla alignment. */
    HIGH("High Accuracy"),

    /** Acceptable precision; minor ambient magnetic variance. */
    MEDIUM("Medium Accuracy"),

    /** Degraded precision; figure-8 calibration recommended. */
    LOW("Low Accuracy"),

    /** Severe magnetic interference; display calibration prompt and Map Line fallback. */
    UNRELIABLE("Interference"),

    /** Device lacks magnetometer hardware; auto-switch to Map Line mode. */
    UNAVAILABLE("No Compass Sensor");

    /** `true` when the user should be warned about magnetic interference or calibration. */
    val needsCalibration: Boolean
        get() = this == LOW || this == UNRELIABLE
}

/**
 * Directional turn instruction relative to the target Qibla azimuth.
 */
enum class QiblaTurnDirection {
    /** User is facing within `±3°` of the Holy Kaaba. */
    ALIGNED,

    /** User should rotate counter-clockwise (left) to align with Qibla. */
    TURN_LEFT,

    /** User should rotate clockwise (right) to align with Qibla. */
    TURN_RIGHT
}

/**
 * Raw heading snapshot emitted by [com.uncaan.mengaji.feature.shalat.data.sensor.CompassSensorProvider].
 *
 * @property trueNorthHeadingDeg Device heading in degrees `[0f..360f)` relative to True North.
 * @property magneticDeclinationDeg Applied World Magnetic Model declination correction in degrees.
 * @property accuracy Current [SensorAccuracy] reported by platform hardware.
 */
data class CompassReading(
    val trueNorthHeadingDeg: Float,
    val magneticDeclinationDeg: Float,
    val accuracy: SensorAccuracy
)

/**
 * Processed real-time Qibla compass telemetry consumed by the presentation layer.
 *
 * @property qiblaBearingDeg True-North Great Circle bearing to the Holy Kaaba (`0.0..360.0`).
 * @property compassCardinal 16-point compass rose cardinal label (e.g., `"WNW"`).
 * @property distanceToKaabaKm Great Circle Haversine distance to Makkah in kilometers.
 * @property deviceHeadingDeg Smoothed True-North heading of the device (`0f..360f`).
 * @property signedDeviationDeg Shortest angular delta to Qibla in `(-180f..180f]`; negative = left, positive = right.
 * @property turnDirection Resulting [QiblaTurnDirection] guidance.
 * @property isAligned `true` when `|signedDeviationDeg| <= 3f`.
 * @property accuracy Current [SensorAccuracy].
 */
data class QiblaTelemetry(
    val qiblaBearingDeg: Double,
    val compassCardinal: String,
    val distanceToKaabaKm: Double,
    val deviceHeadingDeg: Float,
    val signedDeviationDeg: Float,
    val turnDirection: QiblaTurnDirection,
    val isAligned: Boolean,
    val accuracy: SensorAccuracy
)
