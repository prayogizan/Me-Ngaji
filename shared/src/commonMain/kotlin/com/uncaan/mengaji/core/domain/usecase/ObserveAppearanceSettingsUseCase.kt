package com.uncaan.mengaji.core.domain.usecase

import com.uncaan.mengaji.core.domain.model.AppearanceSettings
import com.uncaan.mengaji.core.domain.repository.AppearanceRepository
import kotlinx.coroutines.flow.StateFlow

/**
 * Observes the reactive stream of persisted [AppearanceSettings].
 *
 * Consumed by the root application composable (`App.kt`) and feature ViewModels to drive
 * dynamic typography and Light/Dark/System theming without direct repository coupling.
 *
 * @param repository The [AppearanceRepository] providing reactive appearance state.
 * @see AppearanceRepository
 * @see AppearanceSettings
 */
class ObserveAppearanceSettingsUseCase(
    private val repository: AppearanceRepository
) {

    /**
     * Returns the hot [StateFlow] emitting the current [AppearanceSettings].
     *
     * @return Observable [StateFlow] of [AppearanceSettings].
     */
    operator fun invoke(): StateFlow<AppearanceSettings> = repository.settings
}
