package com.challengeiberia.features.series.domain.usecase

import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.features.series.domain.model.Series
import com.challengeiberia.features.series.domain.repository.SeriesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Validates a non-blank query and delegates to the repository (cache-aware).
 * Emits [Resource.Loading] then the repository result; a blank query emits
 * [Resource.Error] without touching the repository.
 */
class SearchSeriesUseCase(
    private val repository: SeriesRepository,
) {

    operator fun invoke(query: String): Flow<Resource<List<Series>>> = flow {
        if (query.isBlank()) {
            emit(Resource.Error(SEARCH_BLANK_ERROR_CODE))
            return@flow
        }
        emit(Resource.Loading)
        emit(repository.searchSeries(query))
    }

    companion object {
        const val SEARCH_BLANK_ERROR_CODE = 2001
    }
}
