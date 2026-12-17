package com.uncaan.mengaji.feature.shalat.di

import com.uncaan.mengaji.feature.shalat.data.repository.ShalatRepositoryImpl
import com.uncaan.mengaji.feature.shalat.domain.engine.AstronomicalPrayerCalculator
import com.uncaan.mengaji.feature.shalat.domain.engine.HijriCalendarConverter
import com.uncaan.mengaji.feature.shalat.domain.engine.QiblaBearingCalculator
import com.uncaan.mengaji.feature.shalat.domain.repository.ShalatRepository
import com.uncaan.mengaji.feature.shalat.domain.usecase.GetDailyScheduleUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.ObserveQiblaCompassUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.ResolveLocationUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.TogglePrayerCheckInUseCase
import com.uncaan.mengaji.feature.shalat.domain.usecase.UpdateAdhanPreferenceUseCase
import com.uncaan.mengaji.feature.shalat.presentation.ShalatViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Koin dependency injection module for the Daily Shalat Schedule, Qibla Compass & Adhan Alerts feature.
 *
 * Registers pure domain engines, [ShalatRepositoryImpl], single-responsibility use cases,
 * and [ShalatViewModel] following MeNgaji bottom-up DI ordering.
 *
 * Platform-native storage, location, compass, and Adhan scheduler bindings are provided by
 * [com.uncaan.mengaji.core.di.platformModule].
 *
 * @see com.uncaan.mengaji.core.di.initKoin
 */
val shalatModule = module {
    // Pure Domain Engines
    singleOf(::AstronomicalPrayerCalculator)
    singleOf(::QiblaBearingCalculator)
    singleOf(::HijriCalendarConverter)

    // Repository
    singleOf(::ShalatRepositoryImpl) bind ShalatRepository::class

    // Use Cases
    factoryOf(::GetDailyScheduleUseCase)
    factoryOf(::ObserveQiblaCompassUseCase)
    factoryOf(::UpdateAdhanPreferenceUseCase)
    factoryOf(::TogglePrayerCheckInUseCase)
    factoryOf(::ResolveLocationUseCase)

    // ViewModel
    viewModel {
        ShalatViewModel(
            repository = get(),
            getDailyScheduleUseCase = get(),
            observeQiblaCompassUseCase = get(),
            updateAdhanPreferenceUseCase = get(),
            togglePrayerCheckInUseCase = get(),
            resolveLocationUseCase = get(),
            audioPlayer = get(),
            clock = get()
        )
    }
}
