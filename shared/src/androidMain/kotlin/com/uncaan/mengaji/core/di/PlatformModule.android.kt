package com.uncaan.mengaji.core.di

import com.uncaan.mengaji.core.audio.AudioPlayer
import com.uncaan.mengaji.core.audio.AyahAudioPlayer
import com.uncaan.mengaji.feature.quran.data.local.LocalRecitationCache
import com.uncaan.mengaji.feature.quran.data.local.PlatformLocalRecitationCache
import com.uncaan.mengaji.feature.shalat.data.local.PlatformShalatPreferencesStorage
import com.uncaan.mengaji.feature.shalat.data.local.ShalatPreferencesStorage
import com.uncaan.mengaji.feature.shalat.data.notification.AdhanScheduler
import com.uncaan.mengaji.feature.shalat.data.notification.PlatformAdhanScheduler
import com.uncaan.mengaji.feature.shalat.data.sensor.CompassSensorProvider
import com.uncaan.mengaji.feature.shalat.data.sensor.LocationProvider
import com.uncaan.mengaji.feature.shalat.data.sensor.PlatformCompassSensorProvider
import com.uncaan.mengaji.feature.shalat.data.sensor.PlatformLocationProvider
import com.uncaan.mengaji.feature.widget.data.local.LocalAyahCache
import com.uncaan.mengaji.feature.widget.data.local.PlatformLocalAyahCache
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Android-specific Koin dependency injection module.
 *
 * Registers native Android dependencies and platform bindings.
 */
actual val platformModule = module {
    single { AyahAudioPlayer(androidContext()) } bind AudioPlayer::class
    single { PlatformLocalAyahCache(androidContext()) } bind LocalAyahCache::class
    single { PlatformLocalRecitationCache(androidContext()) } bind LocalRecitationCache::class
    single { PlatformShalatPreferencesStorage(androidContext()) } bind ShalatPreferencesStorage::class
    single { PlatformLocationProvider(androidContext()) } bind LocationProvider::class
    single { PlatformCompassSensorProvider(androidContext()) } bind CompassSensorProvider::class
    single { PlatformAdhanScheduler(androidContext()) } bind AdhanScheduler::class
}

