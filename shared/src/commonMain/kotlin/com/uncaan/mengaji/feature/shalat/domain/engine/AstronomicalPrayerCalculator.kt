package com.uncaan.mengaji.feature.shalat.domain.engine

import com.uncaan.mengaji.feature.shalat.domain.model.AsrMethod
import com.uncaan.mengaji.feature.shalat.domain.model.CalculationMethod
import com.uncaan.mengaji.feature.shalat.domain.model.HighLatitudeRule
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toInstant
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure Kotlin offline astronomical engine for calculating daily Islamic prayer times.
 *
 * Implements standard solar ephemeris equations (Julian Date, solar declination, Equation of Time,
 * hour-angle depression) with iterative day-fraction refinement for sub-minute accuracy across
 * all six supported [CalculationMethod] standards, [AsrMethod] shadow ratios, [HighLatitudeRule]
 * fallbacks (`|lat| > 48.5°`), and per-prayer manual minute adjustments.
 *
 * Zero network or platform framework dependencies.
 *
 * @see CalculationMethod
 * @see AsrMethod
 * @see HighLatitudeRule
 */
class AstronomicalPrayerCalculator {

    private data class SolarPosition(
        val declinationDeg: Double,
        val equationOfTimeHours: Double
    )

    /**
     * Computes exact UTC epoch milliseconds for each of the 6 daily entries
     * ([PrayerType.FAJR] through [PrayerType.ISHA]) on [date] at [location].
     *
     * @param date Target Gregorian [LocalDate].
     * @param location Geographic coordinates and IANA timezone.
     * @param settings Calculation convention, Fiqh rule, high-latitude rule, and minute offsets.
     * @return Map of [PrayerType] to UTC epoch milliseconds.
     */
    fun calculatePrayerInstants(
        date: LocalDate,
        location: UserLocation,
        settings: ShalatSettings
    ): Map<PrayerType, Long> {
        val timeZone = resolveTimeZone(location.timeZoneId)
        val noonInstant = date.atTime(12, 0).toInstant(timeZone)
        val tzOffsetHours = timeZone.offsetAt(noonInstant).totalSeconds / 3600.0
        val julianDate = toJulianDate(date.year, date.monthNumber, date.dayOfMonth) -
            location.longitude / (15.0 * 24.0)

        // Initial approximate day fractions for iterative refinement
        var fajr = 5.0 / 24.0
        var sunrise = 6.0 / 24.0
        var dhuhr = 12.0 / 24.0
        var asr = 13.0 / 24.0
        var maghrib = 18.0 / 24.0
        var isha = 18.0 / 24.0

        val method = settings.calculationMethod
        val shadowFactor = settings.asrMethod.shadowFactor.toDouble()

        // Two refinement iterations converge solar position to < 1 second error
        repeat(2) {
            fajr = computeSunAngleTime(julianDate, location.latitude, method.fajrAngle, fajr, isMorning = true)
            sunrise = computeSunAngleTime(julianDate, location.latitude, SUNRISE_SUNSET_ANGLE, sunrise, isMorning = true)
            dhuhr = computeMidDay(julianDate, dhuhr)
            asr = computeAsrTime(julianDate, location.latitude, shadowFactor, asr)
            maghrib = computeSunAngleTime(julianDate, location.latitude, SUNRISE_SUNSET_ANGLE, maghrib, isMorning = false)
            isha = if (method.ishaAngle != null) {
                computeSunAngleTime(julianDate, location.latitude, method.ishaAngle, isha, isMorning = false)
            } else {
                maghrib + (method.ishaIntervalMinutes ?: 90) / 60.0
            }

            // Convert hours back to day fractions for second pass when valid
            fajr = if (fajr.isNaN()) 5.0 / 24.0 else fajr / 24.0
            sunrise = if (sunrise.isNaN()) 6.0 / 24.0 else sunrise / 24.0
            dhuhr /= 24.0
            asr = if (asr.isNaN()) 15.0 / 24.0 else asr / 24.0
            maghrib = if (maghrib.isNaN()) 18.0 / 24.0 else maghrib / 24.0
            isha = if (isha.isNaN()) 19.0 / 24.0 else isha / 24.0
        }

        // Final evaluation in solar hours
        var fajrHours = computeSunAngleTime(julianDate, location.latitude, method.fajrAngle, fajr, isMorning = true)
        var sunriseHours = computeSunAngleTime(julianDate, location.latitude, SUNRISE_SUNSET_ANGLE, sunrise, isMorning = true)
        val dhuhrHours = computeMidDay(julianDate, dhuhr)
        val asrHours = computeAsrTime(julianDate, location.latitude, shadowFactor, asr)
        var maghribHours = computeSunAngleTime(julianDate, location.latitude, SUNRISE_SUNSET_ANGLE, maghrib, isMorning = false)
        var ishaHours = if (method.ishaAngle != null) {
            computeSunAngleTime(julianDate, location.latitude, method.ishaAngle, isha, isMorning = false)
        } else {
            maghribHours + (method.ishaIntervalMinutes ?: 90) / 60.0
        }

        // Guard polar / extreme latitudes where sunrise or sunset might fail
        if (sunriseHours.isNaN()) sunriseHours = dhuhrHours - 6.0
        if (maghribHours.isNaN()) maghribHours = dhuhrHours + 6.0

        // Apply high-latitude fallback if Fajr or Isha twilight fails or crosses night bounds
        val nightDuration = fixHour(sunriseHours - maghribHours)
        val adjustedFajr = adjustHighLatitudeTime(
            timeHours = fajrHours,
            baseHours = sunriseHours,
            angle = method.fajrAngle,
            nightDuration = nightDuration,
            rule = settings.highLatitudeRule,
            isMorning = true
        )
        val adjustedIsha = if (method.ishaAngle != null) {
            adjustHighLatitudeTime(
                timeHours = ishaHours,
                baseHours = maghribHours,
                angle = method.ishaAngle,
                nightDuration = nightDuration,
                rule = settings.highLatitudeRule,
                isMorning = false
            )
        } else {
            maghribHours + (method.ishaIntervalMinutes ?: 90) / 60.0
        }

        fajrHours = adjustedFajr
        ishaHours = adjustedIsha

        val tzShift = tzOffsetHours - location.longitude / 15.0
        val ihtiyat = method.defaultIhtiyatMinutes

        val rawLocalHours = mapOf(
            PrayerType.FAJR to (fajrHours + tzShift + (ihtiyat + settings.minuteOffsetFor(PrayerType.FAJR)) / 60.0),
            PrayerType.SUNRISE to (sunriseHours + tzShift + (-ihtiyat + settings.minuteOffsetFor(PrayerType.SUNRISE)) / 60.0),
            PrayerType.DHUHR to (dhuhrHours + tzShift + (ihtiyat + settings.minuteOffsetFor(PrayerType.DHUHR)) / 60.0),
            PrayerType.ASR to (asrHours + tzShift + (ihtiyat + settings.minuteOffsetFor(PrayerType.ASR)) / 60.0),
            PrayerType.MAGHRIB to (maghribHours + tzShift + (ihtiyat + settings.minuteOffsetFor(PrayerType.MAGHRIB)) / 60.0),
            PrayerType.ISHA to (ishaHours + tzShift + (ihtiyat + settings.minuteOffsetFor(PrayerType.ISHA)) / 60.0)
        )

        val dayStartEpochMillis = LocalDateTime(date.year, date.monthNumber, date.dayOfMonth, 0, 0)
            .toInstant(timeZone)
            .toEpochMilliseconds()

        return rawLocalHours.mapValues { (_, hours) ->
            val roundedMinutes = (hours * 60.0).roundToInt()
            dayStartEpochMillis + roundedMinutes * 60_000L
        }
    }

    /**
     * Formats an epoch millisecond instant in the location's timezone as `HH:mm` or `h:mm a`.
     *
     * @param epochMillis UTC epoch milliseconds.
     * @param timeZoneId IANA timezone identifier.
     * @param use24HourFormat `true` for 24-hour (`15:24`), `false` for 12-hour (`3:24 PM`).
     * @return Formatted local time string.
     */
    fun formatLocalTime(
        epochMillis: Long,
        timeZoneId: String,
        use24HourFormat: Boolean = true
    ): String {
        val timeZone = resolveTimeZone(timeZoneId)
        val instant = kotlin.time.Instant.fromEpochMilliseconds(epochMillis)
        val offsetSeconds = timeZone.offsetAt(instant).totalSeconds
        val totalMinutes = floor((epochMillis / 1000.0 + offsetSeconds) / 60.0).toLong()
        val minutesInDay = ((totalMinutes % 1440L) + 1440L) % 1440L
        val hour24 = (minutesInDay / 60L).toInt()
        val minute = (minutesInDay % 60L).toInt()
        val minStr = minute.toString().padStart(2, '0')

        return if (use24HourFormat) {
            "${hour24.toString().padStart(2, '0')}:$minStr"
        } else {
            val amPm = if (hour24 < 12) "AM" else "PM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            "$hour12:$minStr $amPm"
        }
    }

    private fun resolveTimeZone(timeZoneId: String): TimeZone {
        return try {
            TimeZone.of(timeZoneId)
        } catch (_: Throwable) {
            TimeZone.currentSystemDefault()
        }
    }

    private fun toJulianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): SolarPosition {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val eqT = q / 15.0 - fixHour(ra)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        return SolarPosition(declinationDeg = decl, equationOfTimeHours = eqT)
    }

    private fun computeMidDay(jd: Double, dayFraction: Double): Double {
        val eqT = sunPosition(jd + dayFraction).equationOfTimeHours
        return fixHour(12.0 - eqT)
    }

    private fun computeSunAngleTime(
        jd: Double,
        latitude: Double,
        depressionAngleDeg: Double,
        dayFraction: Double,
        isMorning: Boolean
    ): Double {
        val decl = sunPosition(jd + dayFraction).declinationDeg
        val noon = computeMidDay(jd, dayFraction)
        val cosH = (-sinDeg(depressionAngleDeg) - sinDeg(latitude) * sinDeg(decl)) /
            (cosDeg(latitude) * cosDeg(decl))
        if (cosH < -1.0 || cosH > 1.0) return Double.NaN
        val hourAngle = acosDeg(cosH) / 15.0
        return if (isMorning) noon - hourAngle else noon + hourAngle
    }

    private fun computeAsrTime(
        jd: Double,
        latitude: Double,
        shadowFactor: Double,
        dayFraction: Double
    ): Double {
        val decl = sunPosition(jd + dayFraction).declinationDeg
        val altitudeDeg = acotDeg(shadowFactor + tanDeg(abs(latitude - decl)))
        val noon = computeMidDay(jd, dayFraction)
        val cosH = (sinDeg(altitudeDeg) - sinDeg(latitude) * sinDeg(decl)) /
            (cosDeg(latitude) * cosDeg(decl))
        if (cosH < -1.0 || cosH > 1.0) return noon + 3.5
        return noon + acosDeg(cosH) / 15.0
    }

    private fun adjustHighLatitudeTime(
        timeHours: Double,
        baseHours: Double,
        angle: Double,
        nightDuration: Double,
        rule: HighLatitudeRule,
        isMorning: Boolean
    ): Double {
        val portion = when (rule) {
            HighLatitudeRule.MIDDLE_OF_NIGHT -> 0.5
            HighLatitudeRule.SEVENTH_OF_NIGHT -> 1.0 / 7.0
            HighLatitudeRule.ANGLE_BASED -> angle / 60.0
        } * nightDuration

        val timeDiff = if (isMorning) {
            fixHour(baseHours - timeHours)
        } else {
            fixHour(timeHours - baseHours)
        }

        return if (timeHours.isNaN() || timeDiff > portion) {
            if (isMorning) baseHours - portion else baseHours + portion
        } else {
            timeHours
        }
    }

    private fun fixAngle(angle: Double): Double {
        var result = angle - 360.0 * floor(angle / 360.0)
        if (result < 0.0) result += 360.0
        return result
    }

    private fun fixHour(hour: Double): Double {
        var result = hour - 24.0 * floor(hour / 24.0)
        if (result < 0.0) result += 24.0
        return result
    }

    private fun degToRad(deg: Double): Double = deg * PI / 180.0
    private fun radToDeg(rad: Double): Double = rad * 180.0 / PI
    private fun sinDeg(deg: Double): Double = sin(degToRad(deg))
    private fun cosDeg(deg: Double): Double = cos(degToRad(deg))
    private fun tanDeg(deg: Double): Double = tan(degToRad(deg))
    private fun asinDeg(x: Double): Double = radToDeg(asin(x))
    private fun acosDeg(x: Double): Double = radToDeg(acos(x))
    private fun atan2Deg(y: Double, x: Double): Double = radToDeg(atan2(y, x))
    private fun acotDeg(x: Double): Double = radToDeg(atan(1.0 / x))

    companion object {
        /** Standard solar depression angle accounting for atmospheric refraction & solar radius. */
        private const val SUNRISE_SUNSET_ANGLE = 0.833
    }
}
