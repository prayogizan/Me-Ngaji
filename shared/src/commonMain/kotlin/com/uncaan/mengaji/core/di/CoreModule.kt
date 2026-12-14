package com.uncaan.mengaji.core.di

import com.uncaan.mengaji.core.data.network.HttpClientFactory
import com.uncaan.mengaji.core.data.repository.AppearanceRepositoryImpl
import com.uncaan.mengaji.core.domain.model.AppConfig
import com.uncaan.mengaji.core.domain.repository.AppearanceRepository
import com.uncaan.mengaji.core.domain.usecase.ObserveAppearanceSettingsUseCase
import com.uncaan.mengaji.core.domain.usecase.ResetAppearanceFontSizeUseCase
import com.uncaan.mengaji.core.domain.usecase.UpdateArabicFontSizeUseCase
import com.uncaan.mengaji.core.domain.usecase.UpdateThemeModeUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Core Koin dependency injection module factory.
 *
 * Registers shared singleton components such as [AppConfig], [HttpClientFactory],
 * the I/O coroutine dispatcher, [AppearanceRepository], and app-wide appearance use cases.
 *
 * @param appConfig The application configuration and environment properties. Defaults to [AppConfig.prod].
 * @return Configured Koin [Module].
 * @see AppConfig
 * @see HttpClientFactory
 * @see AppearanceRepository
 */
fun coreModule(appConfig: AppConfig = AppConfig.prod()): Module = module {
    single { appConfig }
    single {
        HttpClientFactory.create(
            baseUrl = get<AppConfig>().baseUrl,
            isDebug = get<AppConfig>().isDebug
        )
    }
    single { Dispatchers.IO }

    // Appearance Repository & Use Cases (CMP-701)
    singleOf(::AppearanceRepositoryImpl) bind AppearanceRepository::class
    factoryOf(::ObserveAppearanceSettingsUseCase)
    factoryOf(::UpdateArabicFontSizeUseCase)
    factoryOf(::UpdateThemeModeUseCase)
    factoryOf(::ResetAppearanceFontSizeUseCase)
}

/**
 * Default core Koin dependency injection module using standard production configuration.
 */
val coreModule: Module = coreModule()

