package com.uncaan.mengaji.feature.shalat.di

import com.uncaan.mengaji.core.audio.AudioPlayer
import com.uncaan.mengaji.feature.shalat.data.local.ShalatPreferencesStorage
import com.uncaan.mengaji.feature.shalat.data.notification.AdhanScheduler
import com.uncaan.mengaji.feature.shalat.data.sensor.CompassSensorProvider
import com.uncaan.mengaji.feature.shalat.data.sensor.LocationProvider
import com.uncaan.mengaji.feature.shalat.domain.repository.ShalatRepository
import com.uncaan.mengaji.feature.shalat.domain.usecase.GetDailyScheduleUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.ObserveQiblaCompassUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.ResolveLocationUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.TogglePrayerCheckInUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.UpdateAdhanPreferenceUseCase
import com.uncaan.mengaji.testutil.FakeAdhanScheduler
import com.uncaan.mengaji.testutil.FakeCompassSensorProvider
import com.uncaan.mengaji.testutil.FakeLocationProvider
import com.uncaan.mengaji.testutil.FakeShalatAudioPlayer
import com.uncaan.mengaji.testutil.FakeShalatPreferencesStorage
import com.uncaan.mengaji.testutil.FixedTestClock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.time.Clock

class ShalatModuleTest {

    private val testPlatformModule = module {
        single<CoroutineDispatcher> { Dispatchers.Unconfined }
        single<Clock> { FixedTestClock(1_797_404_700_000L) }
        single<AudioPlayer> { FakeShalatAudioPlayer() }
        single<ShalatPreferencesStorage> { FakeShalatPreferencesStorage() }
        single<LocationProvider> { FakeLocationProvider() }
        single<CompassSensorProvider> { FakeCompassSensorProvider() }
        single<AdhanScheduler> { FakeAdhanScheduler() }
    }

    @Test
    fun shalatModule_resolvesRepositoryAndAllUseCases() {
        val koin = koinApplication {
            modules(testPlatformModule, shalatModule)
        }.koin

        assertNotNull(koin.get<ShalatRepository>())
        assertNotNull(koin.get<GetDailyScheduleUseCase>())
        assertNotNull(koin.get<ObserveQiblaCompassUseCase>())
        assertNotNull(koin.get<UpdateAdhanPreferenceUseCase>())
        assertNotNull(koin.get<TogglePrayerCheckInUseCase>())
        assertNotNull(koin.get<ResolveLocationUseCase>())
    }
}
