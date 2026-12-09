package com.challengeiberia.features.series.domain.usecase

import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.features.series.domain.model.Series
import com.challengeiberia.features.series.domain.repository.SeriesRepository

/**
 * Persists a favorite toggle for a show (storing its full snapshot) and
 * returns the new state.
 */
class ToggleFavoriteUseCase(
    private val repository: SeriesRepository,
) {

    suspend operator fun invoke(series: Series): Resource<Boolean> =
        repository.toggleFavorite(series)
}
