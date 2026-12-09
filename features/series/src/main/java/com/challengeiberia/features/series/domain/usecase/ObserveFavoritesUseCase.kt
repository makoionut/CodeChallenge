package com.challengeiberia.features.series.domain.usecase

import com.challengeiberia.features.series.domain.model.Series
import com.challengeiberia.features.series.domain.repository.SeriesRepository
import kotlinx.coroutines.flow.Flow

/**
 * Exposes the full favorite series stream from the local data source.
 */
class ObserveFavoritesUseCase(
    private val repository: SeriesRepository,
) {

    operator fun invoke(): Flow<List<Series>> = repository.observeFavorites()
}
