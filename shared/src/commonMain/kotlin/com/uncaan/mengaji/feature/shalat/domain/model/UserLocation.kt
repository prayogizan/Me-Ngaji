package com.uncaan.mengaji.feature.shalat.domain.model

/**
 * Represents a user's geographic location used for offline prayer time and Qibla calculations.
 *
 * Stored strictly on-device and never transmitted to third-party servers.
 *
 * @property latitude Geographic latitude in decimal degrees (`-90.0..90.0`).
 * @property longitude Geographic longitude in decimal degrees (`-180.0..180.0`).
 * @property cityName Human-readable city name (e.g., `"Jakarta"`).
 * @property countryName Full country name (e.g., `"Indonesia"`).
 * @property countryCode ISO 3166-1 alpha-2 country code (e.g., `"ID"`).
 * @property timeZoneId IANA time zone identifier (e.g., `"Asia/Jakarta"`).
 * @property timeZoneLabel Short display abbreviation (e.g., `"WIB"`, `"UTC+7"`).
 * @property isManualSelection `true` if chosen from the offline city catalog; `false` if resolved via GPS.
 */
data class UserLocation(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val countryName: String,
    val countryCode: String,
    val timeZoneId: String,
    val timeZoneLabel: String,
    val isManualSelection: Boolean = false
) {
    /** Compact pill label (e.g., `"Jakarta, ID"`). */
    val shortLabel: String get() = "$cityName, $countryCode"

    /** Full display label (e.g., `"Jakarta, Indonesia"`). */
    val fullLabel: String get() = "$cityName, $countryName"

    companion object {
        /** Default offline fallback location when GPS has not yet been resolved. */
        val DEFAULT_JAKARTA = UserLocation(
            latitude = -6.2088,
            longitude = 106.8456,
            cityName = "Jakarta",
            countryName = "Indonesia",
            countryCode = "ID",
            timeZoneId = "Asia/Jakarta",
            timeZoneLabel = "WIB",
            isManualSelection = true
        )
    }
}

/**
 * Represents a date in the Islamic lunar (Hijri) calendar.
 *
 * @property day Day of the Hijri month (`1..30`).
 * @property month 1-indexed Hijri month (`1..12`).
 * @property monthName English transliterated name of the Hijri month.
 * @property year Hijri year (AH).
 */
data class HijriDate(
    val day: Int,
    val month: Int,
    val monthName: String,
    val year: Int
) {
    /** Formatted human-readable Hijri date string (e.g., `"16 Jumadil Akhir 1448 H"`). */
    fun formatted(): String = "$day $monthName $year H"
}
