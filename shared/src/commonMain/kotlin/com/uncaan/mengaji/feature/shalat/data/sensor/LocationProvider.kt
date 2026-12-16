package com.uncaan.mengaji.feature.shalat.data.sensor

import com.uncaan.mengaji.core.domain.model.AppResult
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation

/**
 * Cross-platform GPS location resolution abstraction.
 *
 * Coordinates are resolved strictly on-device and never transmitted to external servers.
 *
 * @see PlatformLocationProvider
 */
interface LocationProvider {

    /**
     * Reports whether the app currently holds OS location permission (`COARSE`/`FINE` on Android,
     * `WhenInUse`/`Always` on iOS).
     *
     * @return `true` if location permission is granted.
     */
    fun hasLocationPermission(): Boolean

    /**
     * Attempts to obtain the device's current geographic location and resolve city metadata.
     *
     * @return [AppResult.Success] with [UserLocation] or [AppResult.Error] if permission is denied
     *         or location hardware is unavailable.
     */
    suspend fun getCurrentLocation(): AppResult<UserLocation>
}

/**
 * Platform-native implementation of [LocationProvider].
 *
 * - **Android:** Uses framework `LocationManager` (`FUSED_PROVIDER` on API 31+, `GPS`/`NETWORK` fallback).
 * - **iOS:** Uses CoreLocation `CLLocationManager`.
 *
 * @see LocationProvider
 */
expect class PlatformLocationProvider : LocationProvider {
    override fun hasLocationPermission(): Boolean
    override suspend fun getCurrentLocation(): AppResult<UserLocation>
}
