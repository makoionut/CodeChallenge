package com.challengeiberia.features.series.domain.repository

import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.features.series.domain.model.Series
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for the Series feature.
 */
interface SeriesRepository {

    /** Full catalog (page 0). Emits Resource states. */
    suspend fun getCatalog(): Resource<List<Series>>

    /** Search by query. Results are cached per query with 5-minute TTL. */
    suspend fun searchSeries(query: String): Resource<List<Series>>

    /** Observe favorites as a cold Flow from the local data source. */
    fun observeFavorites(): Flow<Set<Long>>

    /** Toggle favorite for a show. Returns the new state. */
    suspend fun toggleFavorite(seriesId: Long): Resource<Boolean>
}
