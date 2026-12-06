package com.challengeiberia.features.series.domain.usecase

import app.cash.turbine.test
import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.features.series.domain.model.Series
import com.challengeiberia.features.series.domain.repository.SeriesRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchSeriesUseCaseTest {

    private val repository: SeriesRepository = mockk()
    private val useCase = SearchSeriesUseCase(repository)

    private fun series(id: Long) = Series(
        id = id,
        name = "Show $id",
        genres = listOf("Drama"),
        premieredYear = 2020,
        rating = 8.0,
        summary = null,
        posterUrl = null,
    )

    @Test
    fun `given blank query when invoke then emits Error without calling repository`() = runTest {
        useCase("   ").test {
            assertEquals(Resource.Error(SearchSeriesUseCase.SEARCH_BLANK_ERROR_CODE), awaitItem())
            awaitComplete()
        }
        coVerify(exactly = 0) { repository.searchSeries(any()) }
    }

    @Test
    fun `given repository returns Success when invoke then emits Loading then Success`() = runTest {
        val results = listOf(series(1))
        coEvery { repository.searchSeries("lost") } returns Resource.Success(results)

        useCase("lost").test {
            assertEquals(Resource.Loading, awaitItem())
            assertEquals(Resource.Success(results), awaitItem())
            awaitComplete()
        }
    }
}
