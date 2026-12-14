package com.uncaan.mengaji.core.data.repository

import com.uncaan.mengaji.core.domain.model.AppThemeMode
import com.uncaan.mengaji.core.domain.model.AppearanceSettings
import com.uncaan.mengaji.testutil.FakeAppearancePreferencesStorage
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Unit tests verifying [AppearanceRepositoryImpl] hydration, clamping, persistence,
 * corrupted-data recovery, and reset semantics.
 */
class AppearanceRepositoryTest {

    private val testDispatcher = StandardTestDispatcher()

    @Test
    fun init_withEmptyStorage_emitsDefaults() {
        val storage = FakeAppearancePreferencesStorage()
        val repository = AppearanceRepositoryImpl(storage, testDispatcher)

        assertEquals(AppearanceSettings(), repository.settings.value)
    }

    @Test
    fun init_withPreSeededStorage_hydratesPersistedSettingsSynchronously() {
        val storage = FakeAppearancePreferencesStorage(
            storedArabicFontSizeSp = 30f,
            storedThemeModeName = AppThemeMode.DARK.name
        )
        val repository = AppearanceRepositoryImpl(storage, testDispatcher)

        val current = repository.settings.value
        assertEquals(30f, current.arabicFontSizeSp)
        assertEquals(16f, current.translationFontSizeSp, absoluteTolerance = 0.01f)
        assertEquals(AppThemeMode.DARK, current.themeMode)
    }

    @Test
    fun init_withCorruptedValues_recoversGracefullyWithoutCrashing() {
        val storage = FakeAppearancePreferencesStorage(
            storedArabicFontSizeSp = Float.NaN,
            storedThemeModeName = "CORRUPTED_VALUE"
        )
        val repository = AppearanceRepositoryImpl(storage, testDispatcher)

        assertEquals(AppearanceSettings.DEFAULT_ARABIC_SP, repository.settings.value.arabicFontSizeSp)
        assertEquals(AppearanceSettings.DEFAULT_TRANSLATION_SP, repository.settings.value.translationFontSizeSp)
        assertEquals(AppThemeMode.SYSTEM, repository.settings.value.themeMode)
    }

    @Test
    fun updateArabicFontSize_clampsUpdatesStateAndPersists() = runTest(testDispatcher) {
        val storage = FakeAppearancePreferencesStorage()
        val repository = AppearanceRepositoryImpl(storage, testDispatcher)

        repository.updateArabicFontSize(42f)

        assertEquals(36f, repository.settings.value.arabicFontSizeSp)
        assertEquals(18f, repository.settings.value.translationFontSizeSp, absoluteTolerance = 0.01f)
        assertEquals(36f, storage.storedArabicFontSizeSp)
        assertEquals(1, storage.saveArabicFontSizeCount)

        repository.updateArabicFontSize(10f)
        assertEquals(18f, repository.settings.value.arabicFontSizeSp)
        assertEquals(12f, repository.settings.value.translationFontSizeSp, absoluteTolerance = 0.01f)
        assertEquals(18f, storage.storedArabicFontSizeSp)
    }

    @Test
    fun updateThemeMode_updatesStateAndPersistsWithoutAlteringFontSize() = runTest(testDispatcher) {
        val storage = FakeAppearancePreferencesStorage(storedArabicFontSizeSp = 32f)
        val repository = AppearanceRepositoryImpl(storage, testDispatcher)

        repository.updateThemeMode(AppThemeMode.DARK)

        assertEquals(AppThemeMode.DARK, repository.settings.value.themeMode)
        assertEquals(32f, repository.settings.value.arabicFontSizeSp)
        assertEquals(AppThemeMode.DARK.name, storage.storedThemeModeName)
        assertEquals(1, storage.saveThemeModeCount)
    }

    @Test
    fun resetFontSize_restoresDefaultsWhilePreservingThemeMode() = runTest(testDispatcher) {
        val storage = FakeAppearancePreferencesStorage(
            storedArabicFontSizeSp = 36f,
            storedThemeModeName = AppThemeMode.DARK.name
        )
        val repository = AppearanceRepositoryImpl(storage, testDispatcher)

        repository.resetFontSize()

        assertEquals(24f, repository.settings.value.arabicFontSizeSp)
        assertEquals(14f, repository.settings.value.translationFontSizeSp)
        assertEquals(AppThemeMode.DARK, repository.settings.value.themeMode)
        assertEquals(24f, storage.storedArabicFontSizeSp)
    }
}
