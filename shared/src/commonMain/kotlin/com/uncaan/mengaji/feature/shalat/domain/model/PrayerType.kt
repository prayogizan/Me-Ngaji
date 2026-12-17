package com.uncaan.mengaji.feature.shalat.domain.model

/**
 * Enumerates the daily prayer and solar boundary entries shown in the Shalat schedule.
 *
 * Includes the five obligatory (Fard) prayers as well as [SUNRISE] (*Syuruq*), which marks
 * the end of the Fajr prayer window and is rendered as a distinct non-fard boundary divider.
 *
 * @property displayName The English name displayed in the schedule UI.
 * @property arabicName The traditional Arabic script name rendered in RTL calligraphy.
 * @property isFard `true` for the 5 obligatory daily prayers; `false` for [SUNRISE].
 */
enum class PrayerType(
    val displayName: String,
    val arabicName: String,
    val isFard: Boolean
) {
    /** Dawn prayer preceding sunrise. */
    FAJR("Fajr", "الفجر", true),

    /** Solar sunrise (*Syuruq*) marking the close of the Fajr window. Non-fard. */
    SUNRISE("Sunrise", "الشروق", false),

    /** Midday prayer after solar zenith. */
    DHUHR("Dhuhr", "الظهر", true),

    /** Afternoon prayer determined by juristic shadow length. */
    ASR("Asr", "العصر", true),

    /** Sunset prayer immediately following solar dusk. */
    MAGHRIB("Maghrib", "المغرب", true),

    /** Night prayer after twilight ends. */
    ISHA("Isha", "العشاء", true);

    companion object {
        /** Ordered list of the five obligatory daily prayers. */
        val fardPrayers: List<PrayerType> = entries.filter { it.isFard }
    }
}
