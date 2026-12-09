package com.challengeiberia.features.series.data.repository

import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.core.common.network.ApiLogger
import com.challengeiberia.core.common.network.safeApiCall
import com.challengeiberia.features.series.data.cache.SearchResultCache
import com.challengeiberia.features.series.data.local.SeriesDao
import com.challengeiberia.features.series.data.mapper.toDomain
import com.challengeiberia.features.series.data.mapper.toEntity
import com.challengeiberia.features.series.data.remote.SeriesApiService
import com.challengeiberia.features.series.domain.model.CastMember
import com.challengeiberia.features.series.domain.model.Series
import com.challengeiberia.features.series.domain.model.SeriesDetails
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
 * (both cache-aware with a 5-minute TTL), favorites via Room, details
 * (full show record + cast) via the remote data source, errors mapped via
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

    private companion object {
        const val CATALOG_CACHE_KEY = "SeriesCatalog"
    }

    override suspend fun getCatalog(): Resource<List<Series>> {
        val cached = searchCache.get(CATALOG_CACHE_KEY, now())
        if (cached != null) {
            ApiLogger.d("CACHE HIT <- getCatalog (${cached.size} series)")
            return Resource.Success(cached)
        }
        ApiLogger.d("CACHE MISS -> getCatalog, fetching from API")
        ApiLogger.d("API CALL -> getCatalog (getShows page=0)")

        return when (val result = safeApiCall { apiService.getShows(page = 0).map { it.toDomain() } }) {
            is Resource.Success -> {
                ApiLogger.d("API OK <- getCatalog (${result.data.size} series), caching")
                searchCache.put(CATALOG_CACHE_KEY, result.data, now())
                result
            }
            is Resource.Error -> {
                ApiLogger.w("API ERROR <- getCatalog, code=${result.code}")
                result
            }
            Resource.Loading -> result
        }
    }

    override suspend fun searchSeries(query: String): Resource<List<Series>> {
        val cached = searchCache.get(query, now())
        if (cached != null) {
            ApiLogger.d("CACHE HIT <- searchSeries query=\"$query\" (${cached.size} results)")
            return Resource.Success(cached)
        }
        ApiLogger.d("CACHE MISS -> searchSeries query=\"$query\", fetching from API")

        return when (val result = safeApiCall { apiService.searchShows(query).map { it.toDomain() } }) {
            is Resource.Success -> {
                ApiLogger.d("API OK <- searchSeries query=\"$query\" (${result.data.size} results), caching")
                searchCache.put(query, result.data, now())
                result
            }
            is Resource.Error -> {
                ApiLogger.w("API ERROR <- searchSeries query=\"$query\", code=${result.code}")
                result
            }
            Resource.Loading -> result
        }
    }

    override fun observeFavorites(): Flow<List<Series>> =
        seriesDao.observeFavoriteSeries().map { entities -> entities.map { it.toDomain() } }

    override suspend fun toggleFavorite(series: Series): Resource<Boolean> =
        try {
            val isFavorite = seriesDao.observeFavoriteIds().firstOrNull()?.contains(series.id) == true
            if (isFavorite) {
                seriesDao.removeFavorite(series.id)
                Resource.Success(false)
            } else {
                seriesDao.addFavorite(series.toEntity(toggledAt = now()))
                Resource.Success(true)
            }
        } catch (e: IOException) {
            Resource.Error(LocalErrorCodes.LOCAL_PERSISTENCE_FAILED)
        } catch (e: Exception) {
            Resource.Error(LocalErrorCodes.LOCAL_PERSISTENCE_FAILED)
        }

    override suspend fun getSeriesDetails(seriesId: Long): Resource<SeriesDetails> {
        ApiLogger.d("API CALL -> getSeriesDetails id=$seriesId")
        return safeApiCall { apiService.getShow(seriesId).toDomain() }
    }

    override suspend fun getCast(seriesId: Long): Resource<List<CastMember>> {
        ApiLogger.d("API CALL -> getCast id=$seriesId")
        return safeApiCall { apiService.getShowCast(seriesId).map { it.toDomain() } }
    }
}
