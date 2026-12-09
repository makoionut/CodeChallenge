package com.challengeiberia.features.series.domain.usecase

import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.features.series.domain.model.Series
import com.challengeiberia.features.series.domain.repository.SeriesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Exposes the catalog merged with the favorite ids stream: each emission is
 * the catalog list with `isFavorite` set according to the latest favorites.
 */
class GetCatalogUseCase(
    private val repository: SeriesRepository,
) {

    operator fun invoke(): Flow<Resource<List<Series>>> =
        combine(
            repository.observeFavorites(),
            kotlinx.coroutines.flow.flow { emit(repository.getCatalog()) },
        ) { favorites, catalogResource ->
            when (catalogResource) {
                is Resource.Success -> Resource.Success(
                    catalogResource.data.map { series ->
                        series.copy(isFavorite = series.id in favorites.map { it.id }.toSet())
                    },
                )
                is Resource.Error -> catalogResource
                Resource.Loading -> catalogResource
            }
        }
}
