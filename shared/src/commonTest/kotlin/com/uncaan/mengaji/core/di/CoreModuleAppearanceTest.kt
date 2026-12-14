package com.uncaan.mengaji.core.di

import com.uncaan.mengaji.core.data.local.AppearancePreferencesStorage
import com.uncaan.mengaji.core.domain.repository.AppearanceRepository
import com.uncaan.mengaji.core.domain.usecase.ObserveAppearanceSettingsUseCase
import com.uncaan.mengaji.core.domain.usecase.ResetAppearanceFontSizeUseCase
import com.uncaan.mengaji.core.domain.usecase.UpdateArabicFontSizeUseCase
import com.uncaan.mengaji.core.domain.usecase.UpdateThemeModeUseCase
import com.uncaan.mengaji.testutil.FakeAppearancePreferencesStorage
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertSame

/**
 * Unit tests verifying Koin DI resolution of [AppearanceRepository] and appearance use cases
 * inside [coreModule].
 */
class CoreModuleAppearanceTest {

    private val testPlatformModule = module {
        single<AppearancePreferencesStorage> { FakeAppearancePreferencesStorage() }
    }

    @Test
    fun coreModule_resolvesAppearanceRepositoryAsSingletonAndAllUseCases() {
        val koin = koinApplication {
            modules(testPlatformModule, coreModule())
        }.koin

        val repo1: AppearanceRepository = koin.get()
        val repo2: AppearanceRepository = koin.get()
        val observeUseCase: ObserveAppearanceSettingsUseCase = koin.get()
        val updateFontUseCase: UpdateArabicFontSizeUseCase = koin.get()
        val updateThemeUseCase: UpdateThemeModeUseCase = koin.get()
        val resetFontUseCase: ResetAppearanceFontSizeUseCase = koin.get()

        assertSame(repo1, repo2)
        assertNotNull(observeUseCase)
        assertNotNull(updateFontUseCase)
        assertNotNull(updateThemeUseCase)
        assertNotNull(resetFontUseCase)
    }
}
