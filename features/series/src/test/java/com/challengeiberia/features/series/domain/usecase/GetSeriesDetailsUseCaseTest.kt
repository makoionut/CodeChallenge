package com.challengeiberia.features.series.domain.usecase

import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.core.common.network.NetworkErrorCodes
import com.challengeiberia.features.series.domain.model.SeriesDetails
import com.challengeiberia.features.series.domain.repository.SeriesRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetSeriesDetailsUseCaseTest {

    private val repository: SeriesRepository = mockk()
    private val useCase = GetSeriesDetailsUseCase(repository)

    private fun details(id: Long = 1) = SeriesDetails(
        id = id,
        name = "Show $id",
        type = "Scripted",
        language = "English",
        genres = listOf("Drama"),
        status = "Ended",
        premieredDate = "2004-09-22",
        endedDate = "2010-05-23",
        averageRuntimeMinutes = 42,
        rating = 8.5,
        officialSite = "https://abc.com/lost",
        networkName = "ABC",
        scheduleSummary = "Wednesdays 21:00",
        summary = "A plane crashes.",
        heroImageUrl = "https://img/original.jpg",
        posterUrl = "https://img/medium.jpg",
    )

    @Test
    fun `given non-positive id when invoke then emits Error without calling repository`() = runTest {
        val result = useCase(0)

        assertEquals(Resource.Error(NetworkErrorCodes.INVALID_SERIES_ID), result)
        coVerify(exactly = 0) { repository.getSeriesDetails(any()) }
    }

    @Test
    fun `given repository returns Success when invoke then returns details`() = runTest {
        val expected = details(42)
        coEvery { repository.getSeriesDetails(42) } returns Resource.Success(expected)

        val result = useCase(42)

        assertEquals(Resource.Success(expected), result)
    }

    @Test
    fun `given repository returns Error when invoke then propagates error`() = runTest {
        coEvery { repository.getSeriesDetails(42) } returns Resource.Error(NetworkErrorCodes.NETWORK_UNAVAILABLE)

        val result = useCase(42)

        assertEquals(Resource.Error(NetworkErrorCodes.NETWORK_UNAVAILABLE), result)
    }
}
