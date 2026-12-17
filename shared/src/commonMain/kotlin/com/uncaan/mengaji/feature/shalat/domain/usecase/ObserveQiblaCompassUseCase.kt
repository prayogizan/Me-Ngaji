package com.uncaan.mengaji.feature.shalat.domain.usecase

import com.uncaan.mengaji.feature.shalat.domain.engine.QiblaBearingCalculator
import com.uncaan.mengaji.feature.shalat.domain.model.QiblaTelemetry
import com.uncaan.mengaji.feature.shalat.domain.model.QiblaTurnDirection
import com.uncaan.mengaji.feature.shalat.domain.model.SensorAccuracy
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import com.uncaan.mengaji.feature.shalat.domain.repository.ShalatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Streams smoothed, True-North Qibla compass telemetry for a given [UserLocation].
 *
 * Applies wrap-safe circular exponential low-pass filtering (`alpha = 0.15f`) to eliminate
 * magnetometer jitter and computes signed turn guidance plus the `±3°` alignment lock state.
 *
 * @param repository Source of live platform compass readings.
 * @param calculator Pure spherical trigonometry Qibla engine.
 */
class ObserveQiblaCompassUseCase(
    private val repository: ShalatRepository,
    private val calculator: QiblaBearingCalculator
) {
    /**
     * Observes real-time [QiblaTelemetry] emissions for [location].
     *
     * @param location User coordinates used for Great Circle bearing, distance, and declination.
     * @return Cold [Flow] of [QiblaTelemetry].
     */
    operator fun invoke(location: UserLocation): Flow<QiblaTelemetry> {
        val bearing = calculator.calculateBearing(location.latitude, location.longitude)
        val cardinal = calculator.toCardinalDirection(bearing)
        val distanceKm = calculator.calculateDistanceKm(location.latitude, location.longitude)

        var smoothedHeading: Float? = null

        return repository.observeCompass(location.latitude, location.longitude).map { reading ->
            val currentSmoothed = smoothedHeading?.let { prev ->
                calculator.smoothHeading(prev, reading.trueNorthHeadingDeg)
            } ?: reading.trueNorthHeadingDeg
            smoothedHeading = currentSmoothed

            val deviation = calculator.calculateSignedDeviation(currentSmoothed, bearing)
            val turnDirection = calculator.evaluateTurnDirection(deviation)

            QiblaTelemetry(
                qiblaBearingDeg = bearing,
                compassCardinal = cardinal,
                distanceToKaabaKm = distanceKm,
                deviceHeadingDeg = currentSmoothed,
                signedDeviationDeg = deviation,
                turnDirection = turnDirection,
                isAligned = turnDirection == QiblaTurnDirection.ALIGNED,
                accuracy = reading.accuracy
            )
        }
    }

    /**
     * Computes a static [QiblaTelemetry] snapshot (without live sensor heading) for immediate
     * hero-card bearing badges and Map Line fallback mode.
     *
     * @param location User coordinates.
     * @param accuracy Sensor accuracy to report. Defaults to [SensorAccuracy.UNAVAILABLE].
     * @return Static [QiblaTelemetry] containing exact bearing and distance.
     */
    fun staticSnapshot(
        location: UserLocation,
        accuracy: SensorAccuracy = SensorAccuracy.UNAVAILABLE
    ): QiblaTelemetry {
        val bearing = calculator.calculateBearing(location.latitude, location.longitude)
        return QiblaTelemetry(
            qiblaBearingDeg = bearing,
            compassCardinal = calculator.toCardinalDirection(bearing),
            distanceToKaabaKm = calculator.calculateDistanceKm(location.latitude, location.longitude),
            deviceHeadingDeg = bearing.toFloat(),
            signedDeviationDeg = 0f,
            turnDirection = QiblaTurnDirection.ALIGNED,
            isAligned = false,
            accuracy = accuracy
        )
    }
}
