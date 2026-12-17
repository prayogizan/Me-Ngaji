package com.uncaan.mengaji.feature.shalat.data.sensor

import com.uncaan.mengaji.feature.shalat.domain.model.CompassReading
import com.uncaan.mengaji.feature.shalat.domain.model.SensorAccuracy
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import platform.CoreLocation.CLHeading
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.darwin.NSObject

/**
 * iOS implementation of [PlatformCompassSensorProvider] backed by CoreLocation [CLLocationManager]
 * heading updates (`CLHeading.trueHeading`).
 *
 * Stops heading updates immediately inside `awaitClose` when the collecting coroutine is cancelled.
 */
actual class PlatformCompassSensorProvider : CompassSensorProvider {

    actual override fun isSensorAvailable(): Boolean = CLLocationManager.headingAvailable()

    actual override fun observeCompass(latitude: Double, longitude: Double): Flow<CompassReading> =
        callbackFlow {
            if (!isSensorAvailable()) {
                trySend(CompassReading(0f, 0f, SensorAccuracy.UNAVAILABLE))
                close()
                return@callbackFlow
            }

            val manager = CLLocationManager()
            val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
                override fun locationManager(manager: CLLocationManager, didUpdateHeading: CLHeading) {
                    val headingAccuracy = didUpdateHeading.headingAccuracy
                    val accuracy = when {
                        headingAccuracy < 0.0 -> SensorAccuracy.UNRELIABLE
                        headingAccuracy <= 15.0 -> SensorAccuracy.HIGH
                        headingAccuracy <= 35.0 -> SensorAccuracy.MEDIUM
                        else -> SensorAccuracy.LOW
                    }
                    val trueHeading = if (didUpdateHeading.trueHeading >= 0.0) {
                        didUpdateHeading.trueHeading.toFloat()
                    } else {
                        didUpdateHeading.magneticHeading.toFloat()
                    }
                    val declination = (trueHeading - didUpdateHeading.magneticHeading.toFloat())
                    trySend(
                        CompassReading(
                            trueNorthHeadingDeg = ((trueHeading % 360f) + 360f) % 360f,
                            magneticDeclinationDeg = declination,
                            accuracy = accuracy
                        )
                    )
                }
            }

            manager.delegate = delegate
            manager.headingFilter = 1.0
            manager.startUpdatingHeading()

            awaitClose {
                manager.stopUpdatingHeading()
                manager.delegate = null
            }
        }
}
