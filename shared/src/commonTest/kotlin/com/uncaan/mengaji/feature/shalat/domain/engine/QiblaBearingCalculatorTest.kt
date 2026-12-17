package com.uncaan.mengaji.feature.shalat.domain.engine

import com.uncaan.mengaji.feature.shalat.domain.model.QiblaTurnDirection
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QiblaBearingCalculatorTest {

    private val calculator = QiblaBearingCalculator()

    @Test
    fun calculateBearing_jakarta_matchesReferenceWithinHalfDegree() {
        val bearing = calculator.calculateBearing(-6.2088, 106.8456)
        assertTrue(abs(bearing - 295.15) <= 0.5, "Expected Jakarta Qibla ~295.15°, got $bearing")
        assertEquals("WNW", calculator.toCardinalDirection(bearing))

        val distanceKm = calculator.calculateDistanceKm(-6.2088, 106.8456)
        assertTrue(abs(distanceKm - 7915.0) <= 25.0, "Expected ~7915 km, got $distanceKm")
    }

    @Test
    fun calculateBearing_globalCities_matchGreatCircleReference() {
        val nyc = calculator.calculateBearing(40.7128, -74.0060)
        assertTrue(abs(nyc - 58.48) <= 0.5, "Expected NYC ~58.5°, got $nyc")
        assertEquals("ENE", calculator.toCardinalDirection(nyc))

        val london = calculator.calculateBearing(51.5074, -0.1278)
        assertTrue(abs(london - 118.99) <= 0.5, "Expected London ~119.0°, got $london")
        assertEquals("ESE", calculator.toCardinalDirection(london))

        val tokyo = calculator.calculateBearing(35.6762, 139.6503)
        assertTrue(abs(tokyo - 293.0) <= 0.5, "Expected Tokyo ~293.0°, got $tokyo")
        assertEquals("WNW", calculator.toCardinalDirection(tokyo))
    }

    @Test
    fun signedDeviation_handlesZero360WrapAndAlignmentThreshold() {
        // Heading 358°, target 2° -> +4° (turn right)
        val rightDelta = calculator.calculateSignedDeviation(358f, 2.0)
        assertEquals(4f, rightDelta, 0.01f)
        assertEquals(QiblaTurnDirection.TURN_RIGHT, calculator.evaluateTurnDirection(rightDelta))

        // Heading 319°, target 295° -> -24° (turn left)
        val leftDelta = calculator.calculateSignedDeviation(319f, 295.0)
        assertEquals(-24f, leftDelta, 0.01f)
        assertEquals(QiblaTurnDirection.TURN_LEFT, calculator.evaluateTurnDirection(leftDelta))

        // Within ±3° -> ALIGNED
        val alignedDelta = calculator.calculateSignedDeviation(297.5f, 295.0)
        assertEquals(QiblaTurnDirection.ALIGNED, calculator.evaluateTurnDirection(alignedDelta))
    }

    @Test
    fun smoothHeading_interpolatesShortestPathAcrossNorth() {
        val smoothed = calculator.smoothHeading(previousDeg = 359f, currentDeg = 1f, alpha = 0.5f)
        assertTrue(smoothed == 0f || abs(smoothed - 360f) < 0.01f, "Expected 0°, got $smoothed")
    }
}
