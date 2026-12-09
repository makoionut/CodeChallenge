package com.challengeiberia.features.series.presentation.viewmodels

import com.challengeiberia.core.common.base.BaseViewModel
import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.core.common.network.NetworkErrorCodes
import com.challengeiberia.features.series.domain.model.SeriesError
import com.challengeiberia.features.series.domain.usecase.GetSeriesCastUseCase
import com.challengeiberia.features.series.domain.usecase.GetSeriesDetailsUseCase
import com.challengeiberia.features.series.presentation.contracts.SeriesDetailsUiEffect
import com.challengeiberia.features.series.presentation.contracts.SeriesDetailsUiEvent
import com.challengeiberia.features.series.presentation.contracts.SeriesDetailsUiState

/**
 * Presentation ViewModel for the Series Details screen.
 *
 * Responsibilities:
 * - load the full show record and the cast in parallel (independent
 *   coroutines so one failure does not cancel the other),
 * - a cast failure hides the cast section without a full-screen error,
 * - retry handling with error-code mapping.
 */
class SeriesDetailsViewModel(
    private val seriesId: Long,
    private val getSeriesDetailsUseCase: GetSeriesDetailsUseCase,
    private val getSeriesCastUseCase: GetSeriesCastUseCase,
) : BaseViewModel<SeriesDetailsUiState, SeriesDetailsUiEvent, SeriesDetailsUiEffect>(SeriesDetailsUiState()) {

    init {
        loadDetails()
    }

    override fun handleEvent(event: SeriesDetailsUiEvent) {
        when (event) {
            SeriesDetailsUiEvent.RetryRequested -> loadDetails()
        }
    }

    private fun loadDetails() {
        setState { copy(isLoading = true, isCastLoading = true, error = null) }
        launch { loadShowRecord() }
        launch { loadCast() }
    }

    private suspend fun loadShowRecord() {
        when (val resource = getSeriesDetailsUseCase(seriesId)) {
            is Resource.Success -> setState {
                copy(isLoading = false, details = resource.data, error = null)
            }
            is Resource.Error -> setState {
                copy(isLoading = false, error = mapCodeToError(resource.code))
            }
            Resource.Loading -> Unit
        }
    }

    private suspend fun loadCast() {
        when (val resource = getSeriesCastUseCase(seriesId)) {
            is Resource.Success -> setState {
                copy(isCastLoading = false, cast = resource.data)
            }
            is Resource.Error -> setState {
                // Non-blocking: hide the cast section, keep the show info usable.
                copy(isCastLoading = false, cast = emptyList())
            }
            Resource.Loading -> Unit
        }
    }

    private fun mapCodeToError(code: Int): SeriesError = when (code) {
        NetworkErrorCodes.NETWORK_UNAVAILABLE -> SeriesError.NETWORK
        NetworkErrorCodes.TIMEOUT -> SeriesError.TIMEOUT
        NetworkErrorCodes.HTTP_ERROR -> SeriesError.HTTP
        else -> SeriesError.UNKNOWN
    }
}
