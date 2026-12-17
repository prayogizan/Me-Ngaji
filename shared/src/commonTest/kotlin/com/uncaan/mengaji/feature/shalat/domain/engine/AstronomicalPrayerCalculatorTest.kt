package com.uncaan.mengaji.feature.shalat.domain.engine

import com.uncaan.mengaji.feature.shalat.domain.model.AsrMethod
import com.uncaan.mengaji.feature.shalat.domain.model.CalculationMethod
import com.uncaan.mengaji.feature.shalat.domain.model.HighLatitudeRule
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AstronomicalPrayerCalculatorTest {

    private val calculator = AstronomicalPrayerCalculator()

    @Test
    fun jakarta_kemenagRi_producesMonotonicOrderedScheduleMatchingReferenceWindow() {
        val date = LocalDate(2026, 12, 16)
        val settings = ShalatSettings(
            calculationMethod = CalculationMethod.KEMENAG_RI,
            asrMethod = AsrMethod.SHAFI_STANDARD
        )

        val instants = calculator.calculatePrayerInstants(date, UserLocation.DEFAULT_JAKARTA, settings)

        val fajr = instants.getValue(PrayerType.FAJR)
        val sunrise = instants.getValue(PrayerType.SUNRISE)
        val dhuhr = instants.getValue(PrayerType.DHUHR)
        val asr = instants.getValue(PrayerType.ASR)
        val maghrib = instants.getValue(PrayerType.MAGHRIB)
        val isha = instants.getValue(PrayerType.ISHA)

        assertTrue(fajr < sunrise, "Fajr must precede Sunrise")
        assertTrue(sunrise < dhuhr, "Sunrise must precede Dhuhr")
        assertTrue(dhuhr < asr, "Dhuhr must precede Asr")
        assertTrue(asr < maghrib, "Asr must precede Maghrib")
        assertTrue(maghrib < isha, "Maghrib must precede Isha")

        // Verify Jakarta mid-December times fall within expected Kemenag RI solar ranges
        val fajrStr = calculator.formatLocalTime(fajr, UserLocation.DEFAULT_JAKARTA.timeZoneId)
        val dhuhrStr = calculator.formatLocalTime(dhuhr, UserLocation.DEFAULT_JAKARTA.timeZoneId)
        val maghribStr = calculator.formatLocalTime(maghrib, UserLocation.DEFAULT_JAKARTA.timeZoneId)

        assertTrue(fajrStr.startsWith("04:"), "Expected Jakarta Dec Fajr around 04:xx, got $fajrStr")
        assertTrue(dhuhrStr.startsWith("11:5") || dhuhrStr.startsWith("12:0"), "Expected Jakarta Dec Dhuhr around 11:5x, got $dhuhrStr")
        assertTrue(maghribStr.startsWith("18:0") || maghribStr.startsWith("17:5"), "Expected Jakarta Dec Maghrib around 18:0x, got $maghribStr")
    }

    @Test
    fun hanafiAsr_occursLaterThanShafiStandard() {
        val date = LocalDate(2026, 6, 21)
        val shafi = calculator.calculatePrayerInstants(
            date,
            UserLocation.DEFAULT_JAKARTA,
            ShalatSettings(asrMethod = AsrMethod.SHAFI_STANDARD)
        )
        val hanafi = calculator.calculatePrayerInstants(
            date,
            UserLocation.DEFAULT_JAKARTA,
            ShalatSettings(asrMethod = AsrMethod.HANAFI)
        )

        val diffMinutes = (hanafi.getValue(PrayerType.ASR) - shafi.getValue(PrayerType.ASR)) / 60_000L
        assertTrue(diffMinutes in 30L..90L, "Hanafi Asr should be 30-90m later than Shafi'i, got $diffMinutes min")
    }

    @Test
    fun ummAlQura_ishaIsExactly90MinutesAfterMaghrib() {
        val makkah = UserLocation(21.4225, 39.8262, "Makkah", "Saudi Arabia", "SA", "Asia/Riyadh", "AST")
        val date = LocalDate(2026, 3, 21)
        val instants = calculator.calculatePrayerInstants(
            date,
            makkah,
            ShalatSettings(calculationMethod = CalculationMethod.UMM_AL_QURA)
        )

        val diffMinutes = (instants.getValue(PrayerType.ISHA) - instants.getValue(PrayerType.MAGHRIB)) / 60_000L
        assertEquals(90L, diffMinutes)
    }

    @Test
    fun manualMinuteOffsets_shiftExactPrayerTimestamp() {
        val date = LocalDate(2026, 12, 16)
        val base = calculator.calculatePrayerInstants(date, UserLocation.DEFAULT_JAKARTA, ShalatSettings())
        val shifted = calculator.calculatePrayerInstants(
            date,
            UserLocation.DEFAULT_JAKARTA,
            ShalatSettings(minuteOffsets = mapOf(PrayerType.ASR to 5, PrayerType.FAJR to -3))
        )

        assertEquals(5 * 60_000L, shifted.getValue(PrayerType.ASR) - base.getValue(PrayerType.ASR))
        assertEquals(-3 * 60_000L, shifted.getValue(PrayerType.FAJR) - base.getValue(PrayerType.FAJR))
    }

    @Test
    fun highLatitudeSummer_oslo_producesValidOrderedTimesWithoutNaN() {
        val oslo = UserLocation(59.9139, 10.7522, "Oslo", "Norway", "NO", "Europe/Oslo", "CEST")
        val summerSolstice = LocalDate(2026, 6, 21)

        HighLatitudeRule.entries.forEach { rule ->
            val instants = calculator.calculatePrayerInstants(
                summerSolstice,
                oslo,
                ShalatSettings(
                    calculationMethod = CalculationMethod.MWL,
                    highLatitudeRule = rule
                )
            )
            assertEquals(6, instants.size)
            assertTrue(instants.getValue(PrayerType.FAJR) < instants.getValue(PrayerType.SUNRISE))
            assertTrue(instants.getValue(PrayerType.MAGHRIB) < instants.getValue(PrayerType.ISHA))
        }
    }
}
