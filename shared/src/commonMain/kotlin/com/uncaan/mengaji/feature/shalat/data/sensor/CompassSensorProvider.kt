package com.uncaan.mengaji.feature.shalat.data.sensor

import com.uncaan.mengaji.feature.shalat.domain.model.CompassReading
import kotlinx.coroutines.flow.Flow

/**
 * Cross-platform magnetometer & orientation sensor stream for real-time True-North Qibla alignment.
 *
 * Implementations MUST unregister native hardware listeners immediately upon Flow cancellation
 * (`awaitClose`) to ensure zero battery drain when the Qibla screen or tab is inactive.
 *
 * @see PlatformCompassSensorProvider
 */
interface CompassSensorProvider {

    /**
     * Reports whether the device possesses compass/magnetometer hardware.
     *
     * @return `true` if compass readings can be produced; `false` triggers Map Line fallback.
     */
    fun isSensorAvailable(): Boolean

    /**
     * Emits a cold [Flow] of True-North [CompassReading] updates corrected for geomagnetic declination
     * at `(latitude, longitude)`.
     *
     * @param latitude User's latitude in decimal degrees.
     * @param longitude User's longitude in decimal degrees.
     * @return Cold [Flow] of [CompassReading] snapshots.
     */
    fun observeCompass(latitude: Double, longitude: Double): Flow<CompassReading>
}

/**
 * Platform-native implementation of [CompassSensorProvider].
 *
 * - **Android:** `SensorManager` (`TYPE_ROTATION_VECTOR` with `ACCELEROMETER`+`MAGNETIC_FIELD` fallback)
 *   + `GeomagneticField` World Magnetic Model declination correction.
 * - **iOS:** CoreLocation `CLLocationManager` heading updates (`CLHeading.trueHeading`).
 *
 * @see CompassSensorProvider
 */
expect class PlatformCompassSensorProvider : CompassSensorProvider {
    override fun isSensorAvailable(): Boolean
    override fun observeCompass(latitude: Double, longitude: Double): Flow<CompassReading>
}
