package com.uncaan.mengaji.feature.shalat.domain.engine

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HijriCalendarConverterTest {

    private val converter = HijriCalendarConverter()

    @Test
    fun toHijri_convertsKnownGregorianDateAccurately() {
        val hijri = converter.toHijri(LocalDate(2026, 12, 16))
        assertEquals(1448, hijri.year)
        assertTrue(hijri.day in 1..30)
        assertTrue(hijri.month in 1..12)
        assertTrue(hijri.formatted().endsWith("1448 H"))
    }

    @Test
    fun toHijri_clampsDayOffsetWithinMinus2ToPlus2() {
        val date = LocalDate(2026, 12, 16)
        val plusTwo = converter.toHijri(date, dayOffset = 2)
        val clampedPlus = converter.toHijri(date, dayOffset = 10)
        assertEquals(plusTwo, clampedPlus)

        val minusTwo = converter.toHijri(date, dayOffset = -2)
        val clampedMinus = converter.toHijri(date, dayOffset = -9)
        assertEquals(minusTwo, clampedMinus)
    }
}
