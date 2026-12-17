package com.uncaan.mengaji.feature.shalat.domain.usecase

import com.uncaan.mengaji.core.domain.model.AppResult
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import com.uncaan.mengaji.feature.shalat.domain.repository.ShalatRepository

/**
 * Resolves the user's geographic location via GPS or offline manual city selection.
 *
 * @param repository The [ShalatRepository] abstraction.
 */
class ResolveLocationUseCase(
    private val repository: ShalatRepository
) {
    /**
     * Resolves the active [UserLocation], optionally forcing a fresh GPS lookup.
     *
     * @param forceRefreshGps `true` to request a live GPS fix; `false` to prefer cached coordinates.
     * @return [AppResult.Success] with resolved [UserLocation] or [AppResult.Error] if GPS failed.
     */
    suspend operator fun invoke(forceRefreshGps: Boolean = false): AppResult<UserLocation> =
        repository.getUserLocation(forceRefreshGps = forceRefreshGps)

    /**
     * Searches the bundled offline catalog of major cities.
     *
     * @param query Free-text query matched against city or country names.
     * @return Matching [UserLocation] list.
     */
    fun searchOfflineCities(query: String = ""): List<UserLocation> =
        repository.searchManualCities(query)

    /**
     * Persists a manually chosen [UserLocation] from the offline catalog.
     *
     * @param location Selected city.
     */
    suspend fun selectManualCity(location: UserLocation) {
        repository.saveManualLocation(location.copy(isManualSelection = true))
    }
}
