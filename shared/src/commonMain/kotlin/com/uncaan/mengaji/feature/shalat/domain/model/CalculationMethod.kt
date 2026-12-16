package com.uncaan.mengaji.feature.shalat.domain.model

/**
 * Regional astronomical calculation conventions for determining Fajr and Isha twilight angles.
 *
 * Each method encodes the solar depression angles (in degrees below the horizon) or fixed
 * post-Maghrib interval endorsed by its governing Islamic authority, along with any standard
 * safety margin (*ihtiyat*) offsets in minutes.
 *
 * @property id Stable serialization key for persistence.
 * @property displayName Human-readable authority name displayed in the preferences sheet.
 * @property angleSummary Compact summary of Fajr/Isha parameters (e.g., `"Fajr 20° / Isha 18°"`).
 * @property fajrAngle Solar depression angle in degrees used to compute Fajr.
 * @property ishaAngle Solar depression angle in degrees for Isha, or `null` when fixed interval applies.
 * @property ishaIntervalMinutes Fixed minutes after Maghrib for Isha (e.g., Umm al-Qura 90 min), or `null`.
 * @property defaultIhtiyatMinutes Default safety buffer minutes added to prayer times (e.g., +2 min for Kemenag RI).
 */
enum class CalculationMethod(
    val id: String,
    val displayName: String,
    val angleSummary: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaIntervalMinutes: Int? = null,
    val defaultIhtiyatMinutes: Int = 0
) {
    /** Indonesian Ministry of Religious Affairs (Kementerian Agama RI). */
    KEMENAG_RI(
        id = "kemenag_ri",
        displayName = "Kemenag RI (Indonesia)",
        angleSummary = "Fajr 20° / Isha 18°",
        fajrAngle = 20.0,
        ishaAngle = 18.0,
        defaultIhtiyatMinutes = 2
    ),

    /** Muslim World League standard widely used in Europe, Far East, and parts of the US. */
    MWL(
        id = "mwl",
        displayName = "Muslim World League (MWL)",
        angleSummary = "Fajr 18° / Isha 17°",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),

    /** Islamic Society of North America standard. */
    ISNA(
        id = "isna",
        displayName = "ISNA (North America)",
        angleSummary = "Fajr 15° / Isha 15°",
        fajrAngle = 15.0,
        ishaAngle = 15.0
    ),

    /** Umm al-Qura University, Makkah (used in Saudi Arabia). */
    UMM_AL_QURA(
        id = "umm_al_qura",
        displayName = "Umm al-Qura (Makkah)",
        angleSummary = "Fajr 18.5° / Isha 90m",
        fajrAngle = 18.5,
        ishaAngle = null,
        ishaIntervalMinutes = 90
    ),

    /** Egyptian General Authority of Survey. */
    EGYPTIAN(
        id = "egyptian",
        displayName = "Egyptian General Authority",
        angleSummary = "Fajr 19.5° / Isha 17.5°",
        fajrAngle = 19.5,
        ishaAngle = 17.5
    ),

    /** University of Islamic Sciences, Karachi. */
    KARACHI(
        id = "karachi",
        displayName = "University of Karachi",
        angleSummary = "Fajr 18° / Isha 18°",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    );

    companion object {
        /**
         * Resolves a [CalculationMethod] by its persistent [id], defaulting to [KEMENAG_RI].
         *
         * @param id The stored method identifier.
         * @return Matching [CalculationMethod] or [KEMENAG_RI] if unrecognized.
         */
        fun fromId(id: String): CalculationMethod =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: KEMENAG_RI
    }
}

/**
 * Juristic school of thought determining the shadow length ratio for the Asr prayer.
 *
 * @property displayName Human-readable label shown in preferences.
 * @property shadowFactor Multiple of object height added to noon shadow length (`1` or `2`).
 */
enum class AsrMethod(
    val displayName: String,
    val shadowFactor: Int
) {
    /** Shafi'i, Maliki, and Hanbali standard (shadow length = 1× object height + noon shadow). */
    SHAFI_STANDARD("Shafi'i (Standard)", 1),

    /** Hanafi juristic method (shadow length = 2× object height + noon shadow). */
    HANAFI("Hanafi", 2)
}

/**
 * Fallback strategy for computing Fajr and Isha at extreme latitudes (`|lat| > 48.5°`)
 * where twilight persists throughout the summer night.
 *
 * @property displayName Human-readable label shown in preferences.
 */
enum class HighLatitudeRule(val displayName: String) {
    /** Estimates Fajr/Isha based on the proportional twilight angle relative to night duration. */
    ANGLE_BASED("Angle-Based"),

    /** Splits the night at solar midnight as the boundary for Fajr and Isha. */
    MIDDLE_OF_NIGHT("Middle of the Night"),

    /** Places Fajr and Isha at one-seventh of the night duration before sunrise / after sunset. */
    SEVENTH_OF_NIGHT("Seventh of the Night")
}
