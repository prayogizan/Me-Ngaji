package com.uncaan.mengaji.feature.quran.presentation

import com.uncaan.mengaji.core.audio.AudioPlayer
import com.uncaan.mengaji.core.audio.AudioRepeatMode
import com.uncaan.mengaji.core.audio.AudioState
import com.uncaan.mengaji.core.audio.AudioTrack
import com.uncaan.mengaji.core.data.repository.AppearanceRepositoryImpl
import com.uncaan.mengaji.core.domain.model.AppResult
import com.uncaan.mengaji.core.domain.model.AppThemeMode
import com.uncaan.mengaji.core.domain.model.AppearanceSettings
import com.uncaan.mengaji.core.domain.usecase.ObserveAppearanceSettingsUseCase
import com.uncaan.mengaji.core.domain.usecase.ResetAppearanceFontSizeUseCase
import com.uncaan.mengaji.core.domain.usecase.UpdateArabicFontSizeUseCase
import com.uncaan.mengaji.core.domain.usecase.UpdateThemeModeUseCase
import com.uncaan.mengaji.feature.quran.domain.model.Ayah
import com.uncaan.mengaji.feature.quran.domain.model.AyahBookmark
import com.uncaan.mengaji.feature.quran.domain.model.LastReadProgress
import com.uncaan.mengaji.feature.quran.domain.model.MushafPage
import com.uncaan.mengaji.feature.quran.domain.model.RevelationType
import com.uncaan.mengaji.feature.quran.domain.model.SurahDetail
import com.uncaan.mengaji.feature.quran.domain.model.SurahSummary
import com.uncaan.mengaji.feature.quran.domain.repository.QuranRepository
import com.uncaan.mengaji.feature.quran.domain.usecase.GetAyahUseCase
import com.uncaan.mengaji.feature.quran.domain.usecase.GetSurahDetailUseCase
import com.uncaan.mengaji.testutil.FakeAppearancePreferencesStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class StubAppearanceQuranRepository : QuranRepository {
    private val sampleAyah = Ayah(
        number = 1,
        text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
        translation = "In the name of Allah, the Entirely Merciful, the Especially Merciful.",
        audioUrl = "https://example.com/audio/1.mp3",
        surahNumber = 1,
        surahName = "Al-Fatihah",
        surahArabicName = "ٱلْفَاتِحَة",
        englishNameTranslation = "The Opening",
        numberInSurah = 1,
        juz = 1,
        page = 1
    )

    override suspend fun getAyah(
        reference: String,
        translationEdition: String,
        recitationEdition: String
    ): AppResult<Ayah> = AppResult.Success(sampleAyah)

    override suspend fun getSurahList(forceRefresh: Boolean): AppResult<List<SurahSummary>> =
        AppResult.Success(emptyList())

    override suspend fun getSurahDetail(
        surahNumber: Int,
        translationEdition: String,
        audioEdition: String
    ): AppResult<SurahDetail> = AppResult.Success(
        SurahDetail(
            number = surahNumber,
            name = "سُورَةُ ٱلْفَاتِحَةِ",
            englishName = "Al-Fatihah",
            englishNameTranslation = "The Opening",
            revelationType = RevelationType.MECCAN,
            numberOfAyahs = 1,
            ayahs = listOf(sampleAyah)
        )
    )

    override suspend fun getMushafPage(
        pageNumber: Int,
        translationEdition: String
    ): AppResult<MushafPage> = AppResult.Error(Exception("Not needed in appearance test"))

    override suspend fun getLastReadProgress(): LastReadProgress? = null
    override suspend fun saveLastReadProgress(progress: LastReadProgress) {}
    override suspend fun getBookmarks(): List<AyahBookmark> = emptyList()
    override suspend fun toggleBookmark(bookmark: AyahBookmark): Boolean = true
}

private class FakePlayingAudioPlayer : AudioPlayer {
    private val _audioState = MutableStateFlow(
        AudioState(
            isPlaying = true,
            currentUrl = "https://example.com/audio/1.mp3",
            currentSurahNumber = 1,
            currentAyahNumberInSurah = 1,
            currentGlobalAyahNumber = 1
        )
    )
    override val audioState: StateFlow<AudioState> = _audioState.asStateFlow()

    var pauseCount: Int = 0
    var stopCount: Int = 0

    override fun play(url: String) {}
    override fun playQueue(tracks: List<AudioTrack>, startIndex: Int) {}
    override fun pause() {
        pauseCount++
        _audioState.value = _audioState.value.copy(isPlaying = false)
    }
    override fun resume() {
        _audioState.value = _audioState.value.copy(isPlaying = true)
    }
    override fun stop() {
        stopCount++
        _audioState.value = AudioState.IDLE
    }
    override fun skipToNext() {}
    override fun skipToPrevious() {}
    override fun setPlaybackSpeed(speed: Float) {}
    override fun setRepeatMode(mode: AudioRepeatMode) {}
    override fun release() {}
}

/**
 * Unit tests verifying [QuranViewModel] reader appearance actions (sheet visibility, font size
 * updates, theme switching, and reset) preserve active audio playback and reader coordinates.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class QuranViewModelAppearanceTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeStorage: FakeAppearancePreferencesStorage
    private lateinit var fakeAudioPlayer: FakePlayingAudioPlayer
    private lateinit var viewModel: QuranViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeStorage = FakeAppearancePreferencesStorage()
        fakeAudioPlayer = FakePlayingAudioPlayer()
        val appearanceRepository = AppearanceRepositoryImpl(fakeStorage, testDispatcher)
        val quranRepo = StubAppearanceQuranRepository()

        viewModel = QuranViewModel(
            getAyahUseCase = GetAyahUseCase(quranRepo),
            audioPlayer = fakeAudioPlayer,
            getSurahDetailUseCase = GetSurahDetailUseCase(quranRepo),
            observeAppearanceSettingsUseCase = ObserveAppearanceSettingsUseCase(appearanceRepository),
            updateArabicFontSizeUseCase = UpdateArabicFontSizeUseCase(appearanceRepository),
            updateThemeModeUseCase = UpdateThemeModeUseCase(appearanceRepository),
            resetAppearanceFontSizeUseCase = ResetAppearanceFontSizeUseCase(appearanceRepository)
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun setAppearanceSheetVisible_togglesWithoutInterruptingAudioOrPosition() = runTest(testDispatcher) {
        viewModel.onAction(QuranUiAction.OpenReader(surahNumber = 1, ayahNumber = 1))
        advanceUntilIdle()

        assertFalse(viewModel.readerState.value.isAppearanceSheetVisible)
        assertTrue(viewModel.audioState.value.isPlaying)

        viewModel.onAction(QuranUiAction.SetAppearanceSheetVisible(true))
        assertTrue(viewModel.readerState.value.isAppearanceSheetVisible)
        assertTrue(viewModel.audioState.value.isPlaying)
        assertEquals(0, fakeAudioPlayer.pauseCount)
        assertEquals(0, fakeAudioPlayer.stopCount)
        assertEquals(1, viewModel.readerState.value.currentSurahNumber)
        assertEquals(1, viewModel.readerState.value.currentAyahNumber)

        viewModel.onAction(QuranUiAction.SetAppearanceSheetVisible(false))
        assertFalse(viewModel.readerState.value.isAppearanceSheetVisible)
        assertTrue(viewModel.audioState.value.isPlaying)
    }

    @Test
    fun updateArabicFontSize_updatesSettingsAndPersistsWithoutInterruptingAudio() = runTest(testDispatcher) {
        viewModel.onAction(QuranUiAction.OpenReader(surahNumber = 1, ayahNumber = 1))
        advanceUntilIdle()

        viewModel.onAction(QuranUiAction.UpdateArabicFontSize(32f))
        advanceUntilIdle()

        assertEquals(32f, viewModel.appearanceSettings.value.arabicFontSizeSp)
        assertEquals(
            AppearanceSettings.translationForArabic(32f),
            viewModel.appearanceSettings.value.translationFontSizeSp,
            absoluteTolerance = 0.01f
        )
        assertEquals(32f, fakeStorage.storedArabicFontSizeSp)
        assertTrue(viewModel.audioState.value.isPlaying)
        assertEquals(0, fakeAudioPlayer.stopCount)
    }

    @Test
    fun updateThemeModeAndResetFontSize_preservesThemeAndActiveAudio() = runTest(testDispatcher) {
        viewModel.onAction(QuranUiAction.OpenReader(surahNumber = 1, ayahNumber = 1))
        advanceUntilIdle()

        viewModel.onAction(QuranUiAction.UpdateArabicFontSize(34f))
        viewModel.onAction(QuranUiAction.UpdateThemeMode(AppThemeMode.DARK))
        advanceUntilIdle()

        assertEquals(AppThemeMode.DARK, viewModel.appearanceSettings.value.themeMode)
        assertEquals(34f, viewModel.appearanceSettings.value.arabicFontSizeSp)

        viewModel.onAction(QuranUiAction.ResetFontSize)
        advanceUntilIdle()

        assertEquals(24f, viewModel.appearanceSettings.value.arabicFontSizeSp)
        assertEquals(14f, viewModel.appearanceSettings.value.translationFontSizeSp)
        assertEquals(AppThemeMode.DARK, viewModel.appearanceSettings.value.themeMode)
        assertTrue(viewModel.audioState.value.isPlaying)
        assertEquals(0, fakeAudioPlayer.stopCount)
    }

    @Test
    fun closeReaderToCatalog_dismissesAppearanceSheet() = runTest(testDispatcher) {
        viewModel.onAction(QuranUiAction.OpenReader(surahNumber = 1, ayahNumber = 1))
        viewModel.onAction(QuranUiAction.SetAppearanceSheetVisible(true))
        advanceUntilIdle()
        assertTrue(viewModel.readerState.value.isAppearanceSheetVisible)

        viewModel.onAction(QuranUiAction.CloseReaderToCatalog)
        advanceUntilIdle()
        assertFalse(viewModel.readerState.value.isAppearanceSheetVisible)
    }
}
