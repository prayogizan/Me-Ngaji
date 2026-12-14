package com.uncaan.mengaji.core.data.repository

import com.uncaan.mengaji.core.data.local.AppearancePreferencesStorage
import com.uncaan.mengaji.core.domain.model.AppThemeMode
import com.uncaan.mengaji.core.domain.model.AppearanceSettings
import com.uncaan.mengaji.core.domain.repository.AppearanceRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/**
 * Production implementation of [AppearanceRepository] backed by [AppearancePreferencesStorage].
 *
 * Hydrates initial settings synchronously on construction so the very first UI frame renders
 * with the user's persisted theme and typography scale (preventing light-to-dark flash on
 * cold start). Persists mutations asynchronously on [ioDispatcher] while immediately updating
 * the reactive [settings] [StateFlow].
 *
 * @param storage Cross-platform local preference storage abstraction.
 * @param ioDispatcher Coroutine dispatcher used for disk persistence. Defaults to [Dispatchers.IO].
 * @see AppearanceRepository
 * @see AppearancePreferencesStorage
 */
class AppearanceRepositoryImpl(
    private val storage: AppearancePreferencesStorage,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AppearanceRepository {

    private val _settings: MutableStateFlow<AppearanceSettings> = MutableStateFlow(loadInitialSettings())

    override val settings: StateFlow<AppearanceSettings> = _settings.asStateFlow()

    override suspend fun updateArabicFontSize(sizeSp: Float) {
        val clampedArabic = AppearanceSettings.clampArabicSp(sizeSp)
        val proportionalTranslation = AppearanceSettings.translationForArabic(clampedArabic)
        _settings.update { current ->
            current.copy(
                arabicFontSizeSp = clampedArabic,
                translationFontSizeSp = proportionalTranslation
            )
        }
        withContext(ioDispatcher) {
            storage.saveArabicFontSizeSp(clampedArabic)
        }
    }

    override suspend fun updateThemeMode(mode: AppThemeMode) {
        _settings.update { current ->
            current.copy(themeMode = mode)
        }
        withContext(ioDispatcher) {
            storage.saveThemeModeName(mode.name)
        }
    }

    override suspend fun resetFontSize() {
        _settings.update { current ->
            current.copy(
                arabicFontSizeSp = AppearanceSettings.DEFAULT_ARABIC_SP,
                translationFontSizeSp = AppearanceSettings.DEFAULT_TRANSLATION_SP
            )
        }
        withContext(ioDispatcher) {
            storage.saveArabicFontSizeSp(AppearanceSettings.DEFAULT_ARABIC_SP)
        }
    }

    private fun loadInitialSettings(): AppearanceSettings {
        val storedArabic = storage.getArabicFontSizeSp()
        val resolvedArabic = if (storedArabic != null) {
            AppearanceSettings.clampArabicSp(storedArabic)
        } else {
            AppearanceSettings.DEFAULT_ARABIC_SP
        }
        val resolvedTranslation = AppearanceSettings.translationForArabic(resolvedArabic)
        val resolvedTheme = AppThemeMode.fromNameOrDefault(storage.getThemeModeName())
        return AppearanceSettings(
            arabicFontSizeSp = resolvedArabic,
            translationFontSizeSp = resolvedTranslation,
            themeMode = resolvedTheme
        )
    }
}
