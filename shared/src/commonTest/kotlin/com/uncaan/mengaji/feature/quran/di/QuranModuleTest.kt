package com.uncaan.mengaji.feature.quran.di

import com.uncaan.mengaji.core.audio.AudioPlayer
import com.uncaan.mengaji.core.audio.AudioRepeatMode
import com.uncaan.mengaji.core.audio.AudioState
import com.uncaan.mengaji.core.audio.AudioTrack
import com.uncaan.mengaji.core.data.local.AppearancePreferencesStorage
import com.uncaan.mengaji.core.di.coreModule
import com.uncaan.mengaji.core.domain.model.AppThemeMode
import com.uncaan.mengaji.feature.quran.data.local.LocalRecitationCache
import com.uncaan.mengaji.feature.quran.data.remote.QuranApiService
import com.uncaan.mengaji.feature.quran.domain.repository.QuranRepository
import com.uncaan.mengaji.feature.quran.domain.usecase.GetAyahUseCase
import com.uncaan.mengaji.feature.quran.domain.usecase.GetBookmarksUseCase
import com.uncaan.mengaji.feature.quran.domain.usecase.GetLastReadUseCase
import com.uncaan.mengaji.feature.quran.domain.usecase.GetMushafPageUseCase
import com.uncaan.mengaji.feature.quran.domain.usecase.GetSurahDetailUseCase
import com.uncaan.mengaji.feature.quran.domain.usecase.GetSurahListUseCase
import com.uncaan.mengaji.feature.quran.domain.usecase.SaveLastReadUseCase
import com.uncaan.mengaji.feature.quran.domain.usecase.ToggleBookmarkUseCase
import com.uncaan.mengaji.feature.quran.presentation.QuranUiAction
import com.uncaan.mengaji.feature.quran.presentation.QuranViewModel
import com.uncaan.mengaji.testutil.FakeAppearancePreferencesStorage
import com.uncaan.mengaji.testutil.FakeLocalRecitationCache
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Unit tests verifying Koin dependency injection configuration for [quranModule].
 *
 * Ensures that [QuranApiService], [QuranRepository], and all domain Use Cases
 * can be resolved cleanly from the Koin container.
 */
class QuranModuleTest {

    private val testCoreModule = module {
        single { HttpClient() }
        single<CoroutineDispatcher> { Dispatchers.Default }
        single<LocalRecitationCache> { FakeLocalRecitationCache() }
    }

    @Test
    fun quranModule_resolvesApiServiceAndRepository() {
        val koin = koinApplication {
            modules(testCoreModule, quranModule)
        }.koin

        val apiService: QuranApiService = koin.get()
        val repository: QuranRepository = koin.get()

        assertNotNull(apiService)
        assertNotNull(repository)
    }

    @Test
    fun quranModule_resolvesAllDomainUseCases() {
        val koin = koinApplication {
            modules(testCoreModule, quranModule)
        }.koin

        val getAyahUseCase: GetAyahUseCase = koin.get()
        val getSurahListUseCase: GetSurahListUseCase = koin.get()
        val getSurahDetailUseCase: GetSurahDetailUseCase = koin.get()
        val getMushafPageUseCase: GetMushafPageUseCase = koin.get()
        val getLastReadUseCase: GetLastReadUseCase = koin.get()
        val saveLastReadUseCase: SaveLastReadUseCase = koin.get()
        val getBookmarksUseCase: GetBookmarksUseCase = koin.get()
        val toggleBookmarkUseCase: ToggleBookmarkUseCase = koin.get()

        assertNotNull(getAyahUseCase)
        assertNotNull(getSurahListUseCase)
        assertNotNull(getSurahDetailUseCase)
        assertNotNull(getMushafPageUseCase)
        assertNotNull(getLastReadUseCase)
        assertNotNull(saveLastReadUseCase)
        assertNotNull(getBookmarksUseCase)
        assertNotNull(toggleBookmarkUseCase)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun quranModule_withCoreModule_resolvesQuranViewModelWithLiveAppearanceUseCases() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val fakeAppearanceStorage = FakeAppearancePreferencesStorage()
            val testPlatformModule = module {
                single<LocalRecitationCache> { FakeLocalRecitationCache() }
                single<AppearancePreferencesStorage> { fakeAppearanceStorage }
                single<AudioPlayer> {
                    object : AudioPlayer {
                        override val audioState: StateFlow<AudioState> = MutableStateFlow(AudioState.IDLE)
                        override fun play(url: String) {}
                        override fun playQueue(tracks: List<AudioTrack>, startIndex: Int) {}
                        override fun pause() {}
                        override fun resume() {}
                        override fun stop() {}
                        override fun skipToNext() {}
                        override fun skipToPrevious() {}
                        override fun setPlaybackSpeed(speed: Float) {}
                        override fun setRepeatMode(mode: AudioRepeatMode) {}
                        override fun release() {}
                    }
                }
            }

            val koin = koinApplication {
                modules(testPlatformModule, coreModule(), quranModule)
            }.koin

            val viewModel: QuranViewModel = koin.get()
            viewModel.onAction(QuranUiAction.UpdateArabicFontSize(32f))
            viewModel.onAction(QuranUiAction.UpdateThemeMode(AppThemeMode.DARK))
            advanceUntilIdle()

            assertEquals(32f, viewModel.appearanceSettings.value.arabicFontSizeSp)
            assertEquals(AppThemeMode.DARK, viewModel.appearanceSettings.value.themeMode)
            assertEquals(32f, fakeAppearanceStorage.storedArabicFontSizeSp)
            assertEquals(AppThemeMode.DARK.name, fakeAppearanceStorage.storedThemeModeName)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
