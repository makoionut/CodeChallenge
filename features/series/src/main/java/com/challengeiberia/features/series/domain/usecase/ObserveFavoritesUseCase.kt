package com.challengeiberia.features.series.domain.usecase

import com.challengeiberia.features.series.domain.repository.SeriesRepository
import kotlinx.coroutines.flow.Flow

/**
 * Exposes the favorite ids stream from the local data source.
 */
class ObserveFavoritesUseCase(
    private val repository: SeriesRepository,
) {

    operator fun invoke(): Flow<Set<Long>> = repository.observeFavorites()
}
