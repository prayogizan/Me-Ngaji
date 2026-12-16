package com.uncaan.mengaji.feature.shalat.data.local

import com.uncaan.mengaji.feature.shalat.data.model.PrayerCheckInHistoryDto
import com.uncaan.mengaji.feature.shalat.data.model.ShalatSettingsDto
import com.uncaan.mengaji.feature.shalat.data.model.UserLocationDto
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import platform.Foundation.NSUserDefaults

/**
 * iOS implementation of [PlatformShalatPreferencesStorage] backed by [NSUserDefaults].
 *
 * Gracefully recovers from malformed JSON payloads without throwing runtime exceptions.
 */
actual class PlatformShalatPreferencesStorage : ShalatPreferencesStorage {

    private val userDefaults: NSUserDefaults = NSUserDefaults.standardUserDefaults

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    actual override fun getSavedLocation(): UserLocationDto? {
        val raw = userDefaults.stringForKey(ShalatPreferencesStorage.KEY_LOCATION) ?: return null
        return try {
            json.decodeFromString<UserLocationDto>(raw)
        } catch (_: Throwable) {
            null
        }
    }

    actual override fun saveLocation(location: UserLocationDto) {
        userDefaults.setObject(json.encodeToString(location), forKey = ShalatPreferencesStorage.KEY_LOCATION)
    }

    actual override fun getSettings(): ShalatSettingsDto? {
        val raw = userDefaults.stringForKey(ShalatPreferencesStorage.KEY_SETTINGS) ?: return null
        return try {
            json.decodeFromString<ShalatSettingsDto>(raw)
        } catch (_: Throwable) {
            null
        }
    }

    actual override fun saveSettings(settings: ShalatSettingsDto) {
        userDefaults.setObject(json.encodeToString(settings), forKey = ShalatPreferencesStorage.KEY_SETTINGS)
    }

    actual override fun getCheckInHistory(): PrayerCheckInHistoryDto {
        val raw = userDefaults.stringForKey(ShalatPreferencesStorage.KEY_CHECK_INS)
            ?: return PrayerCheckInHistoryDto()
        return try {
            json.decodeFromString<PrayerCheckInHistoryDto>(raw)
        } catch (_: Throwable) {
            PrayerCheckInHistoryDto()
        }
    }

    actual override fun saveCheckInHistory(history: PrayerCheckInHistoryDto) {
        userDefaults.setObject(json.encodeToString(history), forKey = ShalatPreferencesStorage.KEY_CHECK_INS)
    }

    actual override fun clear() {
        userDefaults.removeObjectForKey(ShalatPreferencesStorage.KEY_LOCATION)
        userDefaults.removeObjectForKey(ShalatPreferencesStorage.KEY_SETTINGS)
        userDefaults.removeObjectForKey(ShalatPreferencesStorage.KEY_CHECK_INS)
    }
}
