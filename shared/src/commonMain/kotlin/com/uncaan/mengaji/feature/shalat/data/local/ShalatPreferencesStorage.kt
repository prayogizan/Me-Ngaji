package com.uncaan.mengaji.feature.shalat.data.local

import com.uncaan.mengaji.feature.shalat.data.model.PrayerCheckInHistoryDto
import com.uncaan.mengaji.feature.shalat.data.model.ShalatSettingsDto
import com.uncaan.mengaji.feature.shalat.data.model.UserLocationDto

/**
 * Local storage abstraction for persisting Shalat location, calculation/Adhan settings,
 * and daily prayer check-ins strictly on-device.
 *
 * Platform implementations:
 * - **Android:** Backed by private `SharedPreferences`.
 * - **iOS:** Backed by `NSUserDefaults.standardUserDefaults`.
 *
 * @see PlatformShalatPreferencesStorage
 */
interface ShalatPreferencesStorage {

    /**
     * Retrieves the persisted [UserLocationDto], or `null` if none saved or corrupted.
     *
     * @return Stored [UserLocationDto] or `null`.
     */
    fun getSavedLocation(): UserLocationDto?

    /**
     * Persists [location] into on-device local storage.
     *
     * @param location The [UserLocationDto] to store.
     */
    fun saveLocation(location: UserLocationDto)

    /**
     * Retrieves the persisted [ShalatSettingsDto], or `null` if none saved or corrupted.
     *
     * @return Stored [ShalatSettingsDto] or `null`.
     */
    fun getSettings(): ShalatSettingsDto?

    /**
     * Persists [settings] into on-device local storage.
     *
     * @param settings The [ShalatSettingsDto] to store.
     */
    fun saveSettings(settings: ShalatSettingsDto)

    /**
     * Retrieves the persisted [PrayerCheckInHistoryDto], defaulting to empty on absence or corruption.
     *
     * @return Stored [PrayerCheckInHistoryDto].
     */
    fun getCheckInHistory(): PrayerCheckInHistoryDto

    /**
     * Persists [history] into on-device local storage.
     *
     * @param history Updated [PrayerCheckInHistoryDto].
     */
    fun saveCheckInHistory(history: PrayerCheckInHistoryDto)

    /** Clears all persisted Shalat preferences and check-in records. */
    fun clear()

    companion object {
        /** Storage key for serialized [UserLocationDto]. */
        const val KEY_LOCATION = "mengaji_shalat_location_v1"

        /** Storage key for serialized [ShalatSettingsDto]. */
        const val KEY_SETTINGS = "mengaji_shalat_settings_v1"

        /** Storage key for serialized [PrayerCheckInHistoryDto]. */
        const val KEY_CHECK_INS = "mengaji_shalat_checkins_v1"
    }
}

/**
 * Platform-native implementation of [ShalatPreferencesStorage].
 *
 * - **Android:** `SharedPreferences("mengaji_shalat_prefs", MODE_PRIVATE)`.
 * - **iOS:** `NSUserDefaults.standardUserDefaults`.
 *
 * @see ShalatPreferencesStorage
 */
expect class PlatformShalatPreferencesStorage : ShalatPreferencesStorage {
    override fun getSavedLocation(): UserLocationDto?
    override fun saveLocation(location: UserLocationDto)
    override fun getSettings(): ShalatSettingsDto?
    override fun saveSettings(settings: ShalatSettingsDto)
    override fun getCheckInHistory(): PrayerCheckInHistoryDto
    override fun saveCheckInHistory(history: PrayerCheckInHistoryDto)
    override fun clear()
}
