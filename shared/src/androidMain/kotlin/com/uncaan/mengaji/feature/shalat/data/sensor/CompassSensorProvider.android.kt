package com.uncaan.mengaji.feature.shalat.data.sensor

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.uncaan.mengaji.feature.shalat.domain.model.CompassReading
import com.uncaan.mengaji.feature.shalat.domain.model.SensorAccuracy
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Android implementation of [PlatformCompassSensorProvider] backed by [SensorManager].
 *
 * Prefers [Sensor.TYPE_ROTATION_VECTOR] for tilt-compensated fused azimuth and falls back
 * to [Sensor.TYPE_ACCELEROMETER] + [Sensor.TYPE_MAGNETIC_FIELD] on legacy hardware.
 * Applies [GeomagneticField] World Magnetic Model declination correction so emitted headings
 * point to True North. Unregisters listeners immediately in `awaitClose`.
 *
 * @param context Android application context.
 */
actual class PlatformCompassSensorProvider(
    context: Context
) : CompassSensorProvider {

    private val sensorManager: SensorManager? =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    actual override fun isSensorAvailable(): Boolean {
        val sm = sensorManager ?: return false
        return sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            (sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
                sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)
    }

    actual override fun observeCompass(latitude: Double, longitude: Double): Flow<CompassReading> =
        callbackFlow {
            val sm = sensorManager
            if (sm == null || !isSensorAvailable()) {
                trySend(CompassReading(0f, 0f, SensorAccuracy.UNAVAILABLE))
                close()
                return@callbackFlow
            }

            val declination = GeomagneticField(
                latitude.toFloat(),
                longitude.toFloat(),
                0f,
                System.currentTimeMillis()
            ).declination

            val rotationVector = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            val accelerometer = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val magnetometer = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

            val rotationMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            val gravity = FloatArray(3)
            val geomagnetic = FloatArray(3)
            var hasGravity = false
            var hasGeomagnetic = false
            var currentAccuracy = SensorAccuracy.HIGH

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val magneticAzimuthDeg = when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            Math.toDegrees(orientation[0].toDouble()).toFloat()
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            event.values.copyInto(gravity)
                            hasGravity = true
                            computeFallbackAzimuth(gravity, geomagnetic, hasGravity, hasGeomagnetic, rotationMatrix, orientation)
                                ?: return
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            event.values.copyInto(geomagnetic)
                            hasGeomagnetic = true
                            computeFallbackAzimuth(gravity, geomagnetic, hasGravity, hasGeomagnetic, rotationMatrix, orientation)
                                ?: return
                        }
                        else -> return
                    }

                    val trueNorth = ((magneticAzimuthDeg + declination) % 360f + 360f) % 360f
                    trySend(
                        CompassReading(
                            trueNorthHeadingDeg = trueNorth,
                            magneticDeclinationDeg = declination,
                            accuracy = currentAccuracy
                        )
                    )
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    currentAccuracy = mapAccuracy(accuracy)
                }
            }

            if (rotationVector != null) {
                sm.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
            } else {
                if (accelerometer != null) {
                    sm.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
                }
                if (magnetometer != null) {
                    sm.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_UI)
                }
            }

            awaitClose {
                sm.unregisterListener(listener)
            }
        }

    private fun computeFallbackAzimuth(
        gravity: FloatArray,
        geomagnetic: FloatArray,
        hasGravity: Boolean,
        hasGeomagnetic: Boolean,
        rotationMatrix: FloatArray,
        orientation: FloatArray
    ): Float? {
        if (!hasGravity || !hasGeomagnetic) return null
        val success = SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
        if (!success) return null
        SensorManager.getOrientation(rotationMatrix, orientation)
        return Math.toDegrees(orientation[0].toDouble()).toFloat()
    }

    private fun mapAccuracy(accuracy: Int): SensorAccuracy = when (accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> SensorAccuracy.HIGH
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> SensorAccuracy.MEDIUM
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> SensorAccuracy.LOW
        else -> SensorAccuracy.UNRELIABLE
    }
}
