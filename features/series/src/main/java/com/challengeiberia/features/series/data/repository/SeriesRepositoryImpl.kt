package com.challengeiberia.features.series.data.repository

import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.core.common.network.safeApiCall
import com.challengeiberia.features.series.data.cache.SearchResultCache
import com.challengeiberia.features.series.data.local.FavoriteSeriesEntity
import com.challengeiberia.features.series.data.local.SeriesDao
import com.challengeiberia.features.series.data.mapper.toDomain
import com.challengeiberia.features.series.data.remote.SeriesApiService
import com.challengeiberia.features.series.domain.model.Series
import com.challengeiberia.features.series.domain.repository.SeriesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Error codes returned when local (Room) persistence fails.
 */
object LocalErrorCodes {
    const val LOCAL_PERSISTENCE_FAILED = 3001
}

/**
 * Repository implementation: catalog + search via the remote data source
 * (search is cache-aware), favorites via Room, errors mapped via
 * [safeApiCall] and [Resource].
 *
 * The generic catch in [toggleFavorite] is intentional: any local
 * persistence failure must translate to [Resource.Error], never crash.
 */
@Suppress("TooGenericExceptionCaught", "SwallowedException")
class SeriesRepositoryImpl(
    private val apiService: SeriesApiService,
    private val seriesDao: SeriesDao,
    private val searchCache: SearchResultCache,
    private val now: () -> Long = System::currentTimeMillis,
) : SeriesRepository {

    override suspend fun getCatalog(): Resource<List<Series>> =
        safeApiCall { apiService.getShows(page = 0).map { it.toDomain() } }

    override suspend fun searchSeries(query: String): Resource<List<Series>> {
        val cached = searchCache.get(query, now())
        if (cached != null) {
            return Resource.Success(cached)
        }

        return when (val result = safeApiCall { apiService.searchShows(query).map { it.toDomain() } }) {
            is Resource.Success -> {
                searchCache.put(query, result.data, now())
                result
            }
            is Resource.Error -> result
            Resource.Loading -> result
        }
    }

    override fun observeFavorites(): Flow<Set<Long>> =
        seriesDao.observeFavoriteIds().map { it.toSet() }

    override suspend fun toggleFavorite(seriesId: Long): Resource<Boolean> =
        try {
            val isFavorite = seriesDao.observeFavoriteIds().firstOrNull()?.contains(seriesId) == true
            if (isFavorite) {
                seriesDao.removeFavorite(seriesId)
                Resource.Success(false)
            } else {
                seriesDao.addFavorite(
                    FavoriteSeriesEntity(
                        seriesId = seriesId,
                        name = "",
                        posterUrl = null,
                        toggledAt = now(),
                    ),
                )
                Resource.Success(true)
            }
        } catch (e: IOException) {
            Resource.Error(LocalErrorCodes.LOCAL_PERSISTENCE_FAILED)
        } catch (e: Exception) {
            Resource.Error(LocalErrorCodes.LOCAL_PERSISTENCE_FAILED)
        }
}
