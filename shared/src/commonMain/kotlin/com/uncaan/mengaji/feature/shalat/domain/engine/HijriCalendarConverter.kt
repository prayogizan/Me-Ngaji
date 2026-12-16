package com.uncaan.mengaji.feature.shalat.domain.engine

import com.uncaan.mengaji.feature.shalat.domain.model.HijriDate
import kotlinx.datetime.LocalDate
import kotlin.math.floor

/**
 * Pure Kotlin tabular Islamic (Hijri) calendar converter based on the standard Kuwaiti algorithm.
 *
 * Converts any Gregorian [LocalDate] into its corresponding [HijriDate] fully offline and
 * supports a configurable lunar sighting offset (`-2..+2` days).
 *
 * @see HijriDate
 */
class HijriCalendarConverter {

    /**
     * Converts a Gregorian [date] to a [HijriDate], applying optional [dayOffset] (`-2..+2`).
     *
     * @param date Source Gregorian date.
     * @param dayOffset Manual lunar sighting adjustment clamped to `-2..+2` days.
     * @return Computed [HijriDate].
     */
    fun toHijri(date: LocalDate, dayOffset: Int = 0): HijriDate {
        val clampedOffset = dayOffset.coerceIn(MIN_DAY_OFFSET, MAX_DAY_OFFSET)
        val jd = gregorianToJulianDayNumber(date.year, date.monthNumber, date.dayOfMonth) + clampedOffset

        val l = jd - 1948440L + 10632L
        val n = floor((l - 1.0) / 10631.0).toLong()
        val l2 = l - 10631L * n + 354L
        val j = (floor((10985.0 - l2) / 5316.0).toLong()) *
            (floor((50.0 * l2) / 17719.0).toLong()) +
            (floor(l2 / 5670.0).toLong()) *
            (floor((43.0 * l2) / 15238.0).toLong())
        val l3 = l2 - (floor((30.0 - j) / 15.0).toLong()) *
            (floor((17719.0 * j) / 50.0).toLong()) -
            (floor(j / 16.0).toLong()) *
            (floor((15238.0 * j) / 43.0).toLong()) + 29L
        val month = floor((24.0 * l3) / 709.0).toInt().coerceIn(1, 12)
        val day = (l3 - floor((709.0 * month) / 24.0).toLong()).toInt().coerceIn(1, 30)
        val year = (30L * n + j - 30L).toInt()

        return HijriDate(
            day = day,
            month = month,
            monthName = HIJRI_MONTH_NAMES[month - 1],
            year = year
        )
    }

    private fun gregorianToJulianDayNumber(year: Int, month: Int, day: Int): Long {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day.toLong() +
            ((153L * m + 2L) / 5L) +
            365L * y +
            (y / 4L) -
            (y / 100L) +
            (y / 400L) -
            32045L
    }

    companion object {
        /** Minimum allowed manual Hijri day adjustment. */
        const val MIN_DAY_OFFSET: Int = -2

        /** Maximum allowed manual Hijri day adjustment. */
        const val MAX_DAY_OFFSET: Int = 2

        private val HIJRI_MONTH_NAMES = listOf(
            "Muharram",
            "Safar",
            "Rabiul Awal",
            "Rabiul Akhir",
            "Jumadil Awal",
            "Jumadil Akhir",
            "Rajab",
            "Sya'ban",
            "Ramadhan",
            "Syawal",
            "Dzulqa'dah",
            "Dzulhijjah"
        )
    }
}
