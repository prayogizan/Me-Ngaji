package com.uncaan.mengaji.feature.shalat.domain.engine

import com.uncaan.mengaji.feature.shalat.domain.model.QiblaTurnDirection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin spherical trigonometry engine for computing True-North Qibla bearing,
 * Haversine Great Circle distance to the Holy Kaaba, and compass turn guidance.
 *
 * All calculations execute 100% offline with bearing accuracy within `±0.5°` against
 * canonical Great Circle navigation formulas.
 *
 * @see QiblaTurnDirection
 */
class QiblaBearingCalculator {

    /**
     * Computes the initial Great Circle forward azimuth from `(latitude, longitude)`
     * to the Holy Kaaba (`21.4225° N, 39.8262° E`), normalized to `[0.0, 360.0)`.
     *
     * @param latitude User's geographic latitude in decimal degrees (`-90.0..90.0`).
     * @param longitude User's geographic longitude in decimal degrees (`-180.0..180.0`).
     * @return True-North Qibla bearing in degrees `[0.0, 360.0)`.
     */
    fun calculateBearing(latitude: Double, longitude: Double): Double {
        val phi1 = latitude * DEG_TO_RAD
        val phi2 = KAABA_LATITUDE * DEG_TO_RAD
        val deltaLambda = (KAABA_LONGITUDE - longitude) * DEG_TO_RAD

        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)

        val thetaDeg = atan2(y, x) * RAD_TO_DEG
        return ((thetaDeg % 360.0) + 360.0) % 360.0
    }

    /**
     * Computes the Great Circle Haversine distance in kilometers from `(latitude, longitude)`
     * to the Holy Kaaba.
     *
     * @param latitude User's geographic latitude in decimal degrees.
     * @param longitude User's geographic longitude in decimal degrees.
     * @return Distance to the Kaaba in kilometers.
     */
    fun calculateDistanceKm(latitude: Double, longitude: Double): Double {
        val dLat = (KAABA_LATITUDE - latitude) * DEG_TO_RAD
        val dLng = (KAABA_LONGITUDE - longitude) * DEG_TO_RAD
        val lat1 = latitude * DEG_TO_RAD
        val lat2 = KAABA_LATITUDE * DEG_TO_RAD

        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLng / 2.0) * sin(dLng / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_KM * c
    }

    /**
     * Computes the shortest signed angular difference from [deviceHeadingDeg] to [qiblaBearingDeg]
     * in the range `(-180f, 180f]`.
     *
     * - Negative values indicate Qibla lies counter-clockwise (turn left).
     * - Positive values indicate Qibla lies clockwise (turn right).
     *
     * @param deviceHeadingDeg Current True-North device heading in degrees `[0f, 360f)`.
     * @param qiblaBearingDeg Target Qibla bearing in degrees `[0.0, 360.0)`.
     * @return Shortest signed angular delta in degrees `(-180f, 180f]`.
     */
    fun calculateSignedDeviation(deviceHeadingDeg: Float, qiblaBearingDeg: Double): Float {
        var delta = ((qiblaBearingDeg.toFloat() - deviceHeadingDeg + 540f) % 360f) - 180f
        if (delta <= -180f) delta += 360f
        return delta
    }

    /**
     * Evaluates the turn instruction for a given [signedDeviationDeg] using the canonical
     * `±3°` alignment lock threshold.
     *
     * @param signedDeviationDeg Shortest signed angular delta in degrees.
     * @return [QiblaTurnDirection.ALIGNED] if `|signedDeviationDeg| <= 3f`, otherwise left or right.
     */
    fun evaluateTurnDirection(signedDeviationDeg: Float): QiblaTurnDirection = when {
        abs(signedDeviationDeg) <= ALIGNMENT_THRESHOLD_DEG -> QiblaTurnDirection.ALIGNED
        signedDeviationDeg < 0f -> QiblaTurnDirection.TURN_LEFT
        else -> QiblaTurnDirection.TURN_RIGHT
    }

    /**
     * Maps a compass azimuth in degrees to its 16-point cardinal abbreviation (e.g., `"WNW"`).
     *
     * @param degrees Compass bearing in degrees.
     * @return 16-point compass rose abbreviation.
     */
    fun toCardinalDirection(degrees: Double): String {
        val normalized = ((degrees % 360.0) + 360.0) % 360.0
        val index = ((normalized / 22.5).roundToInt()) % 16
        return CARDINAL_DIRECTIONS[index]
    }

    /**
     * Applies wrap-safe circular exponential low-pass smoothing to a raw compass azimuth stream.
     *
     * Prevents `359° -> 1°` discontinuities by interpolating shortest angular deltas.
     *
     * @param previousDeg Previously smoothed azimuth in `[0f, 360f)`.
     * @param currentDeg Newly sampled raw azimuth in `[0f, 360f)`.
     * @param alpha Smoothing factor in `(0f, 1f]`. Defaults to `0.15f`.
     * @return Smoothed azimuth normalized to `[0f, 360f)`.
     */
    fun smoothHeading(previousDeg: Float, currentDeg: Float, alpha: Float = LOW_PASS_ALPHA): Float {
        var delta = ((currentDeg - previousDeg + 540f) % 360f) - 180f
        if (delta <= -180f) delta += 360f
        return ((previousDeg + alpha * delta) % 360f + 360f) % 360f
    }

    companion object {
        /** Latitude of the Holy Kaaba in Makkah, Saudi Arabia. */
        const val KAABA_LATITUDE: Double = 21.4225

        /** Longitude of the Holy Kaaba in Makkah, Saudi Arabia. */
        const val KAABA_LONGITUDE: Double = 39.8262

        /** Mean volumetric radius of Earth in kilometers. */
        const val EARTH_RADIUS_KM: Double = 6371.0

        /** Angular tolerance in degrees within which the user is considered aligned with Qibla. */
        const val ALIGNMENT_THRESHOLD_DEG: Float = 3.0f

        /** Default low-pass filter smoothing factor for 60fps jitter-free dial rotation. */
        const val LOW_PASS_ALPHA: Float = 0.15f

        private const val DEG_TO_RAD: Double = PI / 180.0
        private const val RAD_TO_DEG: Double = 180.0 / PI

        private val CARDINAL_DIRECTIONS = listOf(
            "N", "NNE", "NE", "ENE",
            "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW",
            "W", "WNW", "NW", "NNW"
        )
    }
}
