package com.challengeiberia.features.series.domain.usecase

import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.features.series.domain.repository.SeriesRepository

/**
 * Persists a favorite toggle for a show and returns the new state.
 */
class ToggleFavoriteUseCase(
    private val repository: SeriesRepository,
) {

    suspend operator fun invoke(seriesId: Long): Resource<Boolean> =
        repository.toggleFavorite(seriesId)
}
