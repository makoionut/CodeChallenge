package com.challengeiberia.features.series.presentation.viewmodel

import app.cash.turbine.test
import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.core.common.network.NetworkErrorCodes
import com.challengeiberia.features.series.domain.model.CastMember
import com.challengeiberia.features.series.domain.model.SeriesDetails
import com.challengeiberia.features.series.domain.model.SeriesError
import com.challengeiberia.features.series.domain.usecase.GetSeriesCastUseCase
import com.challengeiberia.features.series.domain.usecase.GetSeriesDetailsUseCase
import com.challengeiberia.features.series.presentation.contracts.SeriesDetailsUiEvent
import com.challengeiberia.features.series.presentation.viewmodels.SeriesDetailsViewModel
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SeriesDetailsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val getSeriesDetailsUseCase: GetSeriesDetailsUseCase = mockk()
    private val getSeriesCastUseCase: GetSeriesCastUseCase = mockk()

    private lateinit var viewModel: SeriesDetailsViewModel

    private fun details(id: Long = 42) = SeriesDetails(
        id = id,
        name = "Lost",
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

    private fun castMember(id: Long) = CastMember(
        personId = id,
        personName = "Actor $id",
        characterName = "Character $id",
        imageUrl = null,
    )

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(testDispatcher)
        coEvery { getSeriesDetailsUseCase(42) } returns Resource.Success(details())
        coEvery { getSeriesCastUseCase(42) } returns Resource.Success(listOf(castMember(1)))
        viewModel = SeriesDetailsViewModel(
            seriesId = 42,
            getSeriesDetailsUseCase = getSeriesDetailsUseCase,
            getSeriesCastUseCase = getSeriesCastUseCase,
        )
        advanceUntilIdle()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `given initial state when screen starts then state becomes Success with details and cast`() = runTest {
        viewModel.uiState.test {
            // setUp already advanced past the transient loading state.
            val loaded = awaitItem()
            assertEquals(details(), loaded.details)
            assertEquals(listOf(castMember(1)), loaded.cast)
            assertFalse(loaded.isLoading)
            assertFalse(loaded.isCastLoading)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `given cast failure when load completes then details visible, cast empty, no full-screen error`() = runTest {
        coEvery { getSeriesCastUseCase(42) } returns Resource.Error(NetworkErrorCodes.NETWORK_UNAVAILABLE)
        val castFailureViewModel = SeriesDetailsViewModel(
            seriesId = 42,
            getSeriesDetailsUseCase = getSeriesDetailsUseCase,
            getSeriesCastUseCase = getSeriesCastUseCase,
        )
        advanceUntilIdle()

        castFailureViewModel.uiState.test {
            val loaded = awaitItem()
            assertEquals(details(), loaded.details)
            assertEquals(emptyList<CastMember>(), loaded.cast)
            assertNull(loaded.error)
            assertFalse(loaded.isLoading)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `given show failure when load completes then error state with retry`() = runTest {
        coEvery { getSeriesDetailsUseCase(42) } returns Resource.Error(NetworkErrorCodes.NETWORK_UNAVAILABLE)
        val showFailureViewModel = SeriesDetailsViewModel(
            seriesId = 42,
            getSeriesDetailsUseCase = getSeriesDetailsUseCase,
            getSeriesCastUseCase = getSeriesCastUseCase,
        )
        advanceUntilIdle()

        showFailureViewModel.uiState.test {
            val state = awaitItem()
            assertNull(state.details)
            assertEquals(SeriesError.NETWORK, state.error)
            assertFalse(state.isLoading)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `given error state when RetryRequested then loading then success`() = runTest {
        var callCount = 0
        coEvery { getSeriesDetailsUseCase(42) } answers {
            callCount += 1
            if (callCount == 1) {
                Resource.Error(NetworkErrorCodes.NETWORK_UNAVAILABLE)
            } else {
                Resource.Success(details())
            }
        }
        val retryViewModel = SeriesDetailsViewModel(
            seriesId = 42,
            getSeriesDetailsUseCase = getSeriesDetailsUseCase,
            getSeriesCastUseCase = getSeriesCastUseCase,
        )
        advanceUntilIdle()

        retryViewModel.onEvent(SeriesDetailsUiEvent.RetryRequested)
        advanceUntilIdle()

        retryViewModel.uiState.test {
            val state = awaitItem()
            assertEquals(details(), state.details)
            assertNull(state.error)
            assertFalse(state.isLoading)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
