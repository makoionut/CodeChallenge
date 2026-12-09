package com.challengeiberia.features.series.domain.repository

import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.features.series.domain.model.CastMember
import com.challengeiberia.features.series.domain.model.Series
import com.challengeiberia.features.series.domain.model.SeriesDetails
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for the Series feature: library (catalog, search,
 * favorites) and details (full show record, cast).
 */
interface SeriesRepository {

    /** Full catalog (page 0). Cached in memory with 5-minute TTL. */
    suspend fun getCatalog(): Resource<List<Series>>

    /** Search by query. Results are cached per query with 5-minute TTL. */
    suspend fun searchSeries(query: String): Resource<List<Series>>

    /** Observe the full favorite series list as a cold Flow from Room. */
    fun observeFavorites(): Flow<List<Series>>

    /** Toggle favorite for a show, persisting its full snapshot. Returns the new state. */
    suspend fun toggleFavorite(series: Series): Resource<Boolean>

    /** Full show record for the details screen. Emits Resource states. */
    suspend fun getSeriesDetails(seriesId: Long): Resource<SeriesDetails>

    /** Cast list for the details screen. Emits Resource states. */
    suspend fun getCast(seriesId: Long): Resource<List<CastMember>>
}
