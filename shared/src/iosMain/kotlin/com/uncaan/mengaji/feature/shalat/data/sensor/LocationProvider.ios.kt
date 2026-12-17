package com.uncaan.mengaji.feature.shalat.data.sensor

import com.uncaan.mengaji.core.domain.model.AppResult
import com.uncaan.mengaji.feature.shalat.data.local.OfflineCityCatalog
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.Foundation.NSTimeZone
import platform.Foundation.abbreviation
import platform.Foundation.localTimeZone

/**
 * iOS implementation of [PlatformLocationProvider] backed by CoreLocation [CLLocationManager].
 *
 * Uses cached CoreLocation coordinates when authorized and resolves city names via
 * [OfflineCityCatalog.nearestCity] to guarantee 100% offline resilience.
 */
@OptIn(ExperimentalForeignApi::class)
actual class PlatformLocationProvider : LocationProvider {

    private val locationManager = CLLocationManager()

    actual override fun hasLocationPermission(): Boolean {
        val status = CLLocationManager.authorizationStatus()
        return status == kCLAuthorizationStatusAuthorizedWhenInUse ||
            status == kCLAuthorizationStatusAuthorizedAlways
    }

    actual override suspend fun getCurrentLocation(): AppResult<UserLocation> {
        if (!hasLocationPermission()) {
            locationManager.requestWhenInUseAuthorization()
            return AppResult.Error(IllegalStateException("Location permission not yet granted"))
        }

        val lastLocation = locationManager.location
            ?: return AppResult.Error(IllegalStateException("No CoreLocation fix available yet"))

        val (lat, lng) = lastLocation.coordinate.useContents { latitude to longitude }
        val nearest = OfflineCityCatalog.nearestCity(lat, lng)
        val localTz = NSTimeZone.localTimeZone

        return AppResult.Success(
            UserLocation(
                latitude = lat,
                longitude = lng,
                cityName = nearest.cityName,
                countryName = nearest.countryName,
                countryCode = nearest.countryCode,
                timeZoneId = localTz.name,
                timeZoneLabel = localTz.abbreviation ?: nearest.timeZoneLabel,
                isManualSelection = false
            )
        )
    }
}
