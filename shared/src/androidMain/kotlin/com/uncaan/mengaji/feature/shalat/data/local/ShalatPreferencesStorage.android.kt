package com.uncaan.mengaji.feature.shalat.data.local

import android.content.Context
import android.content.SharedPreferences
import com.uncaan.mengaji.feature.shalat.data.model.PrayerCheckInHistoryDto
import com.uncaan.mengaji.feature.shalat.data.model.ShalatSettingsDto
import com.uncaan.mengaji.feature.shalat.data.model.UserLocationDto
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Android implementation of [PlatformShalatPreferencesStorage] backed by private [SharedPreferences].
 *
 * Gracefully recovers from malformed or corrupted JSON payloads by returning `null` or empty
 * defaults without throwing runtime exceptions.
 *
 * @param context Android application context used to open shared preferences.
 */
actual class PlatformShalatPreferencesStorage(context: Context) : ShalatPreferencesStorage {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREF_NAME,
        Context.MODE_PRIVATE
    )

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    actual override fun getSavedLocation(): UserLocationDto? {
        val raw = prefs.getString(ShalatPreferencesStorage.KEY_LOCATION, null) ?: return null
        return try {
            json.decodeFromString<UserLocationDto>(raw)
        } catch (_: Throwable) {
            null
        }
    }

    actual override fun saveLocation(location: UserLocationDto) {
        prefs.edit()
            .putString(ShalatPreferencesStorage.KEY_LOCATION, json.encodeToString(location))
            .apply()
    }

    actual override fun getSettings(): ShalatSettingsDto? {
        val raw = prefs.getString(ShalatPreferencesStorage.KEY_SETTINGS, null) ?: return null
        return try {
            json.decodeFromString<ShalatSettingsDto>(raw)
        } catch (_: Throwable) {
            null
        }
    }

    actual override fun saveSettings(settings: ShalatSettingsDto) {
        prefs.edit()
            .putString(ShalatPreferencesStorage.KEY_SETTINGS, json.encodeToString(settings))
            .apply()
    }

    actual override fun getCheckInHistory(): PrayerCheckInHistoryDto {
        val raw = prefs.getString(ShalatPreferencesStorage.KEY_CHECK_INS, null)
            ?: return PrayerCheckInHistoryDto()
        return try {
            json.decodeFromString<PrayerCheckInHistoryDto>(raw)
        } catch (_: Throwable) {
            PrayerCheckInHistoryDto()
        }
    }

    actual override fun saveCheckInHistory(history: PrayerCheckInHistoryDto) {
        prefs.edit()
            .putString(ShalatPreferencesStorage.KEY_CHECK_INS, json.encodeToString(history))
            .apply()
    }

    actual override fun clear() {
        prefs.edit()
            .remove(ShalatPreferencesStorage.KEY_LOCATION)
            .remove(ShalatPreferencesStorage.KEY_SETTINGS)
            .remove(ShalatPreferencesStorage.KEY_CHECK_INS)
            .apply()
    }

    private companion object {
        private const val PREF_NAME = "mengaji_shalat_prefs"
    }
}
