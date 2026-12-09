package com.challengeiberia.features.series.data.repository

import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.core.common.network.NetworkErrorCodes
import com.challengeiberia.features.series.data.cache.SearchResultCache
import com.challengeiberia.features.series.data.dto.CastEntryDto
import com.challengeiberia.features.series.data.dto.CharacterDto
import com.challengeiberia.features.series.data.dto.ImageDto
import com.challengeiberia.features.series.data.dto.NetworkDto
import com.challengeiberia.features.series.data.dto.PersonDto
import com.challengeiberia.features.series.data.dto.RatingDto
import com.challengeiberia.features.series.data.dto.ScheduleDto
import com.challengeiberia.features.series.data.dto.SearchShowDto
import com.challengeiberia.features.series.data.dto.ShowDetailsDto
import com.challengeiberia.features.series.data.dto.ShowDto
import com.challengeiberia.features.series.data.local.SeriesDao
import com.challengeiberia.features.series.data.remote.SeriesApiService
import com.challengeiberia.features.series.domain.model.CastMember
import com.challengeiberia.features.series.domain.model.Series
import com.challengeiberia.features.series.domain.model.SeriesDetails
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

    // region getCatalog — cache behaviors

    @Test
    fun `given first catalog load when getCatalog then calls remote once`() = runTest {
        coEvery { apiService.getShows(any()) } returns listOf(ShowDto(id = 1, name = "Show 1"))

        val expected = listOf(bareSeries(1))
        val result = repository.getCatalog()

        assertEquals(Resource.Success(expected), result)
        coVerify(exactly = 1) { apiService.getShows(any()) }
    }

    @Test
    fun `given catalog cached less than TTL when getCatalog twice then second call does NOT hit remote`() = runTest {
        coEvery { apiService.getShows(any()) } returns listOf(ShowDto(id = 1, name = "Show 1"))

        val first = repository.getCatalog()
        val second = repository.getCatalog()

        assertEquals(Resource.Success(listOf(bareSeries(1))), first)
        assertEquals(first, second)
        coVerify(exactly = 1) { apiService.getShows(any()) }
    }

    @Test
    fun `given catalog cache expired when getCatalog then calls remote again and refreshes`() = runTest {
        coEvery { apiService.getShows(any()) } returns listOf(ShowDto(id = 1, name = "Show 1"))
        repository.getCatalog()

        // Advance time past the TTL and change the remote response.
        currentTime += SearchResultCache.CACHE_TTL_MS + 1
        coEvery { apiService.getShows(any()) } returns listOf(ShowDto(id = 2, name = "Show 2"))

        val expected = listOf(bareSeries(2))
        val result = repository.getCatalog()

        assertEquals(Resource.Success(expected), result)
        coVerify(exactly = 2) { apiService.getShows(any()) }
    }

    // endregion

    // region toggleFavorite

    @Test
    fun `given toggleFavorite when show not favorited then adds full snapshot and returns true`() = runTest {
        every { seriesDao.observeFavoriteIds() } returns flowOf(emptyList())

        val result = repository.toggleFavorite(series(42))

        assertEquals(Resource.Success(true), result)
        coVerify(exactly = 1) {
            seriesDao.addFavorite(
                match { entity ->
                    entity.seriesId == 42L &&
                        entity.name == "Show 42" &&
                        entity.genres == "Drama" &&
                        entity.premieredYear == 2020 &&
                        entity.rating == 8.0
                },
            )
        }
        coVerify(exactly = 0) { seriesDao.removeFavorite(any()) }
    }

    @Test
    fun `given toggleFavorite when show already favorited then removes row and returns false`() = runTest {
        every { seriesDao.observeFavoriteIds() } returns flowOf(listOf(42L))

        val result = repository.toggleFavorite(series(42))

        assertEquals(Resource.Success(false), result)
        coVerify(exactly = 1) { seriesDao.removeFavorite(42L) }
        coVerify(exactly = 0) { seriesDao.addFavorite(any()) }
    }

    // endregion

    // region getSeriesDetails — mapping behaviors

    @Test
    fun `given remote success when getSeriesDetails then maps all fields with fallbacks`() = runTest {
        coEvery { apiService.getShow(42) } returns ShowDetailsDto(
            id = 42,
            name = "Lost",
            type = "Scripted",
            language = "English",
            genres = listOf("Drama", "Adventure"),
            status = "Ended",
            averageRuntime = 42,
            premiered = "2004-09-22",
            ended = "2010-05-23",
            officialSite = "https://abc.com/lost",
            schedule = ScheduleDto(time = "21:00", days = listOf("Wednesday")),
            rating = RatingDto(average = 8.5),
            network = null,
            webChannel = NetworkDto(name = "Netflix"),
            summary = "<p>A plane <b>crashes</b>.</p>",
            image = ImageDto(medium = "https://img/medium.jpg", original = "https://img/original.jpg"),
        )

        val result = repository.getSeriesDetails(42)

        val expected = SeriesDetails(
            id = 42,
            name = "Lost",
            type = "Scripted",
            language = "English",
            genres = listOf("Drama", "Adventure"),
            status = "Ended",
            premieredDate = "2004-09-22",
            endedDate = "2010-05-23",
            averageRuntimeMinutes = 42,
            rating = 8.5,
            officialSite = "https://abc.com/lost",
            networkName = "Netflix",
            scheduleSummary = "Wednesday 21:00",
            summary = "A plane crashes.",
            heroImageUrl = "https://img/original.jpg",
            posterUrl = "https://img/medium.jpg",
        )
        assertEquals(Resource.Success(expected), result)
    }

    @Test
    fun `given network failure when getSeriesDetails then emits Error`() = runTest {
        coEvery { apiService.getShow(42) } throws IOException()

        val result = repository.getSeriesDetails(42)

        assertEquals(Resource.Error(NetworkErrorCodes.NETWORK_UNAVAILABLE), result)
    }

    // endregion

    // region getCast — mapping behaviors

    @Test
    fun `given remote success when getCast then maps person and character`() = runTest {
        coEvery { apiService.getShowCast(42) } returns listOf(
            CastEntryDto(
                person = PersonDto(id = 1, name = "Matthew Fox", image = ImageDto(medium = "https://img/fox.jpg")),
                character = CharacterDto(name = "Jack Shephard"),
            ),
            CastEntryDto(
                person = PersonDto(id = 2, name = "Evangeline Lilly"),
                character = null,
            ),
        )

        val result = repository.getCast(42)

        val expected = listOf(
            CastMember(
                personId = 1,
                personName = "Matthew Fox",
                characterName = "Jack Shephard",
                imageUrl = "https://img/fox.jpg",
            ),
            CastMember(personId = 2, personName = "Evangeline Lilly", characterName = null, imageUrl = null),
        )
        assertEquals(Resource.Success(expected), result)
    }

    @Test
    fun `given network failure when getCast then emits Error`() = runTest {
        coEvery { apiService.getShowCast(42) } throws IOException()

        val result = repository.getCast(42)

        assertEquals(Resource.Error(NetworkErrorCodes.NETWORK_UNAVAILABLE), result)
    }

    // endregion
}
