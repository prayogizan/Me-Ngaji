package com.uncaan.mengaji.feature.shalat.data.sensor

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.uncaan.mengaji.core.domain.model.AppResult
import com.uncaan.mengaji.feature.shalat.data.local.OfflineCityCatalog
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

/**
 * Android implementation of [PlatformLocationProvider] using the Android framework [LocationManager].
 *
 * Avoids Google Play Services dependency so location works across AOSP and GMS-free devices.
 * Falls back to [OfflineCityCatalog.nearestCity] whenever reverse geocoding is offline or unavailable.
 *
 * @param context Android application context.
 */
actual class PlatformLocationProvider(
    private val context: Context
) : LocationProvider {

    private val appContext: Context = context.applicationContext

    actual override fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    actual override suspend fun getCurrentLocation(): AppResult<UserLocation> {
        if (!hasLocationPermission()) {
            return AppResult.Error(SecurityException("Location permission denied"))
        }

        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return AppResult.Error(IllegalStateException("LocationManager unavailable"))

        val location: Location? = try {
            resolveBestLocation(locationManager)
        } catch (e: Throwable) {
            return AppResult.Error(e, e.message ?: "Unable to obtain device location")
        }

        if (location == null) {
            return AppResult.Error(IllegalStateException("No GPS fix available. Select a city manually."))
        }

        val nearestFallback = OfflineCityCatalog.nearestCity(location.latitude, location.longitude)
        val geocoded = reverseGeocodeOrNull(location.latitude, location.longitude)
        val systemTz = TimeZone.getDefault()

        val resolved = UserLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            cityName = geocoded?.first ?: nearestFallback.cityName,
            countryName = geocoded?.second ?: nearestFallback.countryName,
            countryCode = geocoded?.third ?: nearestFallback.countryCode,
            timeZoneId = systemTz.id,
            timeZoneLabel = systemTz.getDisplayName(false, TimeZone.SHORT, Locale.ENGLISH),
            isManualSelection = false
        )
        return AppResult.Success(resolved)
    }

    @SuppressLint("MissingPermission")
    private suspend fun resolveBestLocation(locationManager: LocationManager): Location? {
        val candidateProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }.filter { provider ->
            runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)
        }

        val lastKnown = candidateProviders
            .mapNotNull { provider -> runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }

        if (lastKnown != null && (System.currentTimeMillis() - lastKnown.time) < FRESH_FIX_MAX_AGE_MS) {
            return lastKnown
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val activeProvider = candidateProviders.firstOrNull() ?: return lastKnown
            val fresh = withTimeoutOrNull(GPS_FIX_TIMEOUT_MS) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    runCatching {
                        locationManager.getCurrentLocation(
                            activeProvider,
                            signal,
                            appContext.mainExecutor
                        ) { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            if (fresh != null) return fresh
        }

        return lastKnown
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeOrNull(lat: Double, lng: Double): Triple<String, String, String>? {
        if (!Geocoder.isPresent()) return null
        return runCatching {
            val geocoder = Geocoder(appContext, Locale.ENGLISH)
            val address = geocoder.getFromLocation(lat, lng, 1)?.firstOrNull() ?: return null
            val city = address.locality ?: address.subAdminArea ?: address.adminArea ?: return null
            val country = address.countryName ?: return null
            val code = address.countryCode ?: return null
            Triple(city, country, code)
        }.getOrNull()
    }

    private companion object {
        private const val FRESH_FIX_MAX_AGE_MS = 10 * 60 * 1000L
        private const val GPS_FIX_TIMEOUT_MS = 6_000L
    }
}
