package com.challengeiberia.features.series.presentation.contracts

import com.challengeiberia.features.series.domain.model.CastMember
import com.challengeiberia.features.series.domain.model.SeriesDetails
import com.challengeiberia.features.series.domain.model.SeriesError

/**
 * UI state for the Series Details screen.
 */
data class SeriesDetailsUiState(
    val isLoading: Boolean = false,
    val details: SeriesDetails? = null,
    val cast: List<CastMember> = emptyList(),
    val isCastLoading: Boolean = false,
    val error: SeriesError? = null,
)

/**
 * Incoming UI events for the Series Details screen.
 */
sealed interface SeriesDetailsUiEvent {
    data object RetryRequested : SeriesDetailsUiEvent
}

/**
 * One-shot effects for the Series Details screen.
 */
sealed interface SeriesDetailsUiEffect {
    data class ShowSnackbar(val errorCode: SeriesError) : SeriesDetailsUiEffect
}
