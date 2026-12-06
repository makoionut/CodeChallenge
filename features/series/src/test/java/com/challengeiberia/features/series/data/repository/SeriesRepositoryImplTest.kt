package com.challengeiberia.features.series.data.repository

import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.features.series.data.cache.SearchResultCache
import com.challengeiberia.features.series.data.dto.SearchShowDto
import com.challengeiberia.features.series.data.dto.ShowDto
import com.challengeiberia.features.series.data.local.SeriesDao
import com.challengeiberia.features.series.data.remote.SeriesApiService
import com.challengeiberia.features.series.domain.model.Series
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException

class SeriesRepositoryImplTest {

    private val apiService: SeriesApiService = mockk()
    private val seriesDao: SeriesDao = mockk(relaxed = true)
    private val searchCache = SearchResultCache()

    private lateinit var repository: SeriesRepositoryImpl

    private var currentTime = 1_000_000L

    private fun series(id: Long) = Series(
        id = id,
        name = "Show $id",
        genres = listOf("Drama"),
        premieredYear = 2020,
        rating = 8.0,
        summary = null,
        posterUrl = null,
    )

    /** Domain shape produced by mapping a bare ShowDto(id, name). */
    private fun bareSeries(id: Long) =
        series(id).copy(genres = emptyList(), premieredYear = null, rating = null)

    private fun searchDto(id: Long, name: String) = listOf(
        SearchShowDto(
            score = 1.0,
            show = ShowDto(id = id, name = name),
        ),
    )

    @Before
    fun setUp() {
        currentTime = 1_000_000L
        repository = SeriesRepositoryImpl(
            apiService = apiService,
            seriesDao = seriesDao,
            searchCache = searchCache,
            now = { currentTime },
        )
    }

    // region searchSeries — cache behaviors

    @Test
    fun `given valid cached result when searchSeries then returns cache and remote is NOT called`() = runTest {
        val cached = listOf(series(1))
        searchCache.put("lost", cached, currentTime)

        val result = repository.searchSeries("lost")

        assertEquals(Resource.Success(cached), result)
        coVerify(exactly = 0) { apiService.searchShows(any()) }
    }

    @Test
    fun `given expired cached result when searchSeries then calls remote and updates cache`() = runTest {
        val stale = listOf(series(1))
        searchCache.put("lost", stale, currentTime)
        // Advance time past the TTL.
        currentTime += SearchResultCache.CACHE_TTL_MS + 1
        coEvery { apiService.searchShows("lost") } returns searchDto(2, "Show 2")

        val expected = listOf(bareSeries(2))
        val result = repository.searchSeries("lost")

        assertEquals(Resource.Success(expected), result)
        assertEquals(expected, searchCache.get("lost", currentTime))
    }

    @Test
    fun `given no cached result when searchSeries then calls remote and stores result in cache`() = runTest {
        coEvery { apiService.searchShows("lost") } returns searchDto(1, "Show 1")

        val expected = listOf(bareSeries(1))
        val result = repository.searchSeries("lost")

        assertEquals(Resource.Success(expected), result)
        assertEquals(expected, searchCache.get("lost", currentTime))
        coVerify(exactly = 1) { apiService.searchShows("lost") }
    }

    @Test
    fun `given remote failure when searchSeries then emits Error and cache is unchanged`() = runTest {
        coEvery { apiService.searchShows("lost") } throws IOException("no network")

        val result = repository.searchSeries("lost")

        assertEquals(Resource.Error(1001), result)
        assertEquals(null, searchCache.get("lost", currentTime))
    }

    // endregion

    // region toggleFavorite

    @Test
    fun `given toggleFavorite when show not favorited then adds row and returns true`() = runTest {
        every { seriesDao.observeFavoriteIds() } returns flowOf(emptyList())

        val result = repository.toggleFavorite(42)

        assertEquals(Resource.Success(true), result)
        coVerify(exactly = 1) { seriesDao.addFavorite(any()) }
        coVerify(exactly = 0) { seriesDao.removeFavorite(any()) }
    }

    @Test
    fun `given toggleFavorite when show already favorited then removes row and returns false`() = runTest {
        every { seriesDao.observeFavoriteIds() } returns flowOf(listOf(42L))

        val result = repository.toggleFavorite(42)

        assertEquals(Resource.Success(false), result)
        coVerify(exactly = 1) { seriesDao.removeFavorite(42L) }
        coVerify(exactly = 0) { seriesDao.addFavorite(any()) }
    }

    // endregion
}
