package com.uncaan.mengaji.feature.shalat.domain.model

/**
 * Notification delivery mode configurable independently for each daily prayer.
 *
 * @property displayName Human-readable label shown in the Adhan preferences sheet.
 */
enum class AlertType(val displayName: String) {
    /** Plays the selected Muadzin Adhan audio alert. */
    FULL_ADHAN("Full Adhan"),

    /** Plays a gentle non-intrusive chime notification. */
    GENTLE_CHIME("Gentle Chime"),

    /** Mutes audio alerts for this prayer (silent notification or disabled). */
    SILENT("Silent")
}

/**
 * Selectable Muadzin reciters for Adhan notifications and inline audio previews.
 *
 * @property id Stable persistence identifier.
 * @property displayName Full name of the Muadzin reciter.
 * @property styleLabel Regional recitation style descriptor.
 * @property durationLabel Formatted duration of the full Adhan preview.
 * @property previewAudioUrl HTTPS stream URL played via `AudioPlayer` for inline preview.
 * @property androidSoundKey Android notification channel/raw sound identifier.
 * @property iosCafFileName Bundled iOS `.caf` notification clip filename (`<= 30s` compliant).
 */
enum class MuadzinReciter(
    val id: String,
    val displayName: String,
    val styleLabel: String,
    val durationLabel: String,
    val previewAudioUrl: String,
    val androidSoundKey: String,
    val iosCafFileName: String
) {
    /** Sheikh Mishary Rashid Alafasy (Kuwait / Makkah style). */
    MISHARY_ALAFASY(
        id = "mishary_alafasy",
        displayName = "Mishary Rashid Alafasy",
        styleLabel = "Makkah Style",
        durationLabel = "03:18",
        previewAudioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3",
        androidSoundKey = "adhan_alafasy",
        iosCafFileName = "adhan_alafasy_28s.caf"
    ),

    /** Masjid al-Haram (Makkah) traditional call to prayer. */
    MAKKAH(
        id = "makkah",
        displayName = "Masjid al-Haram (Makkah)",
        styleLabel = "Hijazi Traditional",
        durationLabel = "03:45",
        previewAudioUrl = "https://cdn.islamic.network/quran/audio/128/ar.abdurrahmaansudais/1.mp3",
        androidSoundKey = "adhan_makkah",
        iosCafFileName = "adhan_makkah_28s.caf"
    ),

    /** Al-Masjid an-Nabawi (Madinah) traditional call to prayer. */
    MADINAH(
        id = "madinah",
        displayName = "Masjid an-Nabawi (Madinah)",
        styleLabel = "Madani Traditional",
        durationLabel = "03:32",
        previewAudioUrl = "https://cdn.islamic.network/quran/audio/128/ar.hudhaify/1.mp3",
        androidSoundKey = "adhan_madinah",
        iosCafFileName = "adhan_madinah_28s.caf"
    );

    companion object {
        /**
         * Resolves a [MuadzinReciter] by its persistent [id], defaulting to [MISHARY_ALAFASY].
         *
         * @param id Stored reciter identifier.
         * @return Matching [MuadzinReciter] or [MISHARY_ALAFASY].
         */
        fun fromId(id: String): MuadzinReciter =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MISHARY_ALAFASY
    }
}

/**
 * Alert configuration for an individual daily prayer.
 *
 * @property alertType Selected [AlertType] (`FULL_ADHAN`, `GENTLE_CHIME`, or `SILENT`).
 * @property prePrayerMinutes Preparation reminder lead time in minutes (`0`, `5`, `10`, `15`, or `30`).
 */
data class PrayerAlertConfig(
    val alertType: AlertType = AlertType.FULL_ADHAN,
    val prePrayerMinutes: Int = 10
) {
    /** Compact status summary for display under prayer rows (e.g., `"Full Adhan • 10m reminder"`). */
    fun summaryLabel(): String = buildString {
        append(alertType.displayName)
        if (alertType != AlertType.SILENT && prePrayerMinutes > 0) {
            append(" • ${prePrayerMinutes}m reminder")
        }
    }

    companion object {
        /** Supported pre-prayer preparation lead times in minutes (`0` = Off). */
        val ALLOWED_PRE_PRAYER_MINUTES: List<Int> = listOf(0, 5, 10, 15, 30)
    }
}

/**
 * Aggregated user preferences governing prayer calculation, Fiqh rules, and Adhan notifications.
 *
 * @property calculationMethod Selected astronomical [CalculationMethod].
 * @property asrMethod Juristic shadow ratio method for Asr ([AsrMethod]).
 * @property highLatitudeRule Fallback rule for latitudes above `48.5°`.
 * @property hijriDayOffset Manual lunar sighting offset in days (`-2..+2`).
 * @property minuteOffsets Manual per-prayer minute corrections (`-10..+10`).
 * @property selectedMuadzin Active [MuadzinReciter] for Adhan alerts and preview.
 * @property prayerAlerts Per-prayer [PrayerAlertConfig] map keyed by [PrayerType].
 * @property use24HourFormat `true` to format times as `HH:mm`; `false` for `h:mm a`.
 */
data class ShalatSettings(
    val calculationMethod: CalculationMethod = CalculationMethod.KEMENAG_RI,
    val asrMethod: AsrMethod = AsrMethod.SHAFI_STANDARD,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.ANGLE_BASED,
    val hijriDayOffset: Int = 0,
    val minuteOffsets: Map<PrayerType, Int> = emptyMap(),
    val selectedMuadzin: MuadzinReciter = MuadzinReciter.MISHARY_ALAFASY,
    val prayerAlerts: Map<PrayerType, PrayerAlertConfig> = defaultPrayerAlerts(),
    val use24HourFormat: Boolean = true
) {
    /**
     * Returns the configured [PrayerAlertConfig] for [prayerType], or a safe default.
     *
     * @param prayerType The target prayer.
     * @return The [PrayerAlertConfig] applied to [prayerType].
     */
    fun alertFor(prayerType: PrayerType): PrayerAlertConfig =
        prayerAlerts[prayerType] ?: PrayerAlertConfig()

    /**
     * Returns the manual minute adjustment for [prayerType], defaulting to `0`.
     *
     * @param prayerType The target prayer.
     * @return Minute offset in `-10..10`.
     */
    fun minuteOffsetFor(prayerType: PrayerType): Int =
        minuteOffsets[prayerType] ?: 0

    companion object {
        /** Default alert matrix enabling Full Adhan for Fajr–Maghrib and Gentle Chime for Isha. */
        fun defaultPrayerAlerts(): Map<PrayerType, PrayerAlertConfig> = mapOf(
            PrayerType.FAJR to PrayerAlertConfig(AlertType.FULL_ADHAN, 10),
            PrayerType.DHUHR to PrayerAlertConfig(AlertType.FULL_ADHAN, 10),
            PrayerType.ASR to PrayerAlertConfig(AlertType.FULL_ADHAN, 10),
            PrayerType.MAGHRIB to PrayerAlertConfig(AlertType.FULL_ADHAN, 10),
            PrayerType.ISHA to PrayerAlertConfig(AlertType.GENTLE_CHIME, 10)
        )
    }
}
