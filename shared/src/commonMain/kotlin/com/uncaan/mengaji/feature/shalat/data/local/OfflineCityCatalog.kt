package com.uncaan.mengaji.feature.shalat.data.local

import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Bundled 100% offline catalog of major Indonesian and global cities for manual location
 * selection when GPS permission is denied or reverse geocoding is unavailable.
 */
object OfflineCityCatalog {

    /** Curated offline city directory covering Indonesia, Southeast Asia, Middle East, Europe, Americas, and Oceania. */
    val cities: List<UserLocation> = listOf(
        UserLocation.DEFAULT_JAKARTA,
        UserLocation(-6.9175, 107.6191, "Bandung", "Indonesia", "ID", "Asia/Jakarta", "WIB", true),
        UserLocation(-7.2575, 112.7521, "Surabaya", "Indonesia", "ID", "Asia/Jakarta", "WIB", true),
        UserLocation(-7.7956, 110.3695, "Yogyakarta", "Indonesia", "ID", "Asia/Jakarta", "WIB", true),
        UserLocation(-6.9667, 110.4167, "Semarang", "Indonesia", "ID", "Asia/Jakarta", "WIB", true),
        UserLocation(3.5952, 98.6722, "Medan", "Indonesia", "ID", "Asia/Jakarta", "WIB", true),
        UserLocation(-2.9761, 104.7754, "Palembang", "Indonesia", "ID", "Asia/Jakarta", "WIB", true),
        UserLocation(5.5483, 95.3238, "Banda Aceh", "Indonesia", "ID", "Asia/Jakarta", "WIB", true),
        UserLocation(-0.9471, 100.4172, "Padang", "Indonesia", "ID", "Asia/Jakarta", "WIB", true),
        UserLocation(-5.1477, 119.4327, "Makassar", "Indonesia", "ID", "Asia/Makassar", "WITA", true),
        UserLocation(-8.6705, 115.2126, "Denpasar", "Indonesia", "ID", "Asia/Makassar", "WITA", true),
        UserLocation(-1.2379, 116.8529, "Balikpapan", "Indonesia", "ID", "Asia/Makassar", "WITA", true),
        UserLocation(-3.3194, 114.5908, "Banjarmasin", "Indonesia", "ID", "Asia/Makassar", "WITA", true),
        UserLocation(-2.5916, 140.6690, "Jayapura", "Indonesia", "ID", "Asia/Jayapura", "WIT", true),
        UserLocation(21.4225, 39.8262, "Makkah", "Saudi Arabia", "SA", "Asia/Riyadh", "AST", true),
        UserLocation(24.4672, 39.6112, "Madinah", "Saudi Arabia", "SA", "Asia/Riyadh", "AST", true),
        UserLocation(24.7136, 46.6753, "Riyadh", "Saudi Arabia", "SA", "Asia/Riyadh", "AST", true),
        UserLocation(3.1390, 101.6869, "Kuala Lumpur", "Malaysia", "MY", "Asia/Kuala_Lumpur", "MYT", true),
        UserLocation(1.3521, 103.8198, "Singapore", "Singapore", "SG", "Asia/Singapore", "SGT", true),
        UserLocation(4.9031, 114.9398, "Bandar Seri Begawan", "Brunei", "BN", "Asia/Brunei", "BNT", true),
        UserLocation(25.2048, 55.2708, "Dubai", "United Arab Emirates", "AE", "Asia/Dubai", "GST", true),
        UserLocation(25.2854, 51.5310, "Doha", "Qatar", "QA", "Asia/Qatar", "AST", true),
        UserLocation(30.0444, 31.2357, "Cairo", "Egypt", "EG", "Africa/Cairo", "EET", true),
        UserLocation(41.0082, 28.9784, "Istanbul", "Turkey", "TR", "Europe/Istanbul", "TRT", true),
        UserLocation(24.8607, 67.0011, "Karachi", "Pakistan", "PK", "Asia/Karachi", "PKT", true),
        UserLocation(31.5204, 74.3587, "Lahore", "Pakistan", "PK", "Asia/Karachi", "PKT", true),
        UserLocation(23.8103, 90.4125, "Dhaka", "Bangladesh", "BD", "Asia/Dhaka", "BST", true),
        UserLocation(28.6139, 77.2090, "New Delhi", "India", "IN", "Asia/Kolkata", "IST", true),
        UserLocation(51.5074, -0.1278, "London", "United Kingdom", "GB", "Europe/London", "GMT", true),
        UserLocation(48.8566, 2.3522, "Paris", "France", "FR", "Europe/Paris", "CET", true),
        UserLocation(52.5200, 13.4050, "Berlin", "Germany", "DE", "Europe/Berlin", "CET", true),
        UserLocation(52.3676, 4.9041, "Amsterdam", "Netherlands", "NL", "Europe/Amsterdam", "CET", true),
        UserLocation(59.9139, 10.7522, "Oslo", "Norway", "NO", "Europe/Oslo", "CET", true),
        UserLocation(40.7128, -74.0060, "New York", "United States", "US", "America/New_York", "EST", true),
        UserLocation(34.0522, -118.2437, "Los Angeles", "United States", "US", "America/Los_Angeles", "PST", true),
        UserLocation(41.8781, -87.6298, "Chicago", "United States", "US", "America/Chicago", "CST", true),
        UserLocation(43.6532, -79.3832, "Toronto", "Canada", "CA", "America/Toronto", "EST", true),
        UserLocation(35.6762, 139.6503, "Tokyo", "Japan", "JP", "Asia/Tokyo", "JST", true),
        UserLocation(37.5665, 126.9780, "Seoul", "South Korea", "KR", "Asia/Seoul", "KST", true),
        UserLocation(-33.8688, 151.2093, "Sydney", "Australia", "AU", "Australia/Sydney", "AEDT", true),
        UserLocation(-37.8136, 144.9631, "Melbourne", "Australia", "AU", "Australia/Melbourne", "AEDT", true)
    )

    /**
     * Filters [cities] case-insensitively by city name, country name, or country code.
     *
     * @param query Free-text search query. Blank returns the complete catalog.
     * @return Matching list of [UserLocation] entries.
     */
    fun search(query: String): List<UserLocation> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return cities
        return cities.filter { city ->
            city.cityName.contains(trimmed, ignoreCase = true) ||
                city.countryName.contains(trimmed, ignoreCase = true) ||
                city.countryCode.equals(trimmed, ignoreCase = true)
        }
    }

    /**
     * Finds the geographically nearest city in [cities] to `(latitude, longitude)` as an offline
     * reverse-geocoding fallback.
     *
     * @param latitude GPS latitude in decimal degrees.
     * @param longitude GPS longitude in decimal degrees.
     * @return Nearest [UserLocation] metadata entry.
     */
    fun nearestCity(latitude: Double, longitude: Double): UserLocation {
        return cities.minByOrNull { city ->
            haversineKm(latitude, longitude, city.latitude, city.longitude)
        } ?: UserLocation.DEFAULT_JAKARTA
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val rad = PI / 180.0
        val dLat = (lat2 - lat1) * rad
        val dLon = (lon2 - lon1) * rad
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1 * rad) * cos(lat2 * rad) * sin(dLon / 2.0) * sin(dLon / 2.0)
        return 6371.0 * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
    }
}
