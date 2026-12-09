package com.challengeiberia.features.series.presentation.contracts

import com.challengeiberia.features.series.domain.model.Series
import com.challengeiberia.features.series.domain.model.SeriesError

/**
 * UI state for the Series screen.
 */
data class SeriesUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val topPopular: List<Series> = emptyList(),
    val catalog: List<Series> = emptyList(),
    val visibleShows: List<Series> = emptyList(),
    val availableGenres: List<String> = emptyList(),
    val selectedGenre: String? = null,
    val favoritesOnly: Boolean = false,
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val searchResults: List<Series>? = null,
    val favorites: List<Series> = emptyList(),
    val error: SeriesError? = null,
)

/**
 * Incoming UI events for the Series screen.
 */
sealed interface SeriesUiEvent {
    data class SearchQueryChanged(val query: String) : SeriesUiEvent
    data object SearchSubmitted : SeriesUiEvent
    data object ClearSearch : SeriesUiEvent
    data class GenreFilterSelected(val genre: String?) : SeriesUiEvent
    data object FavoritesFilterToggled : SeriesUiEvent
    data class FavoriteToggled(val series: Series) : SeriesUiEvent
    data object RefreshRequested : SeriesUiEvent
    data object RetryRequested : SeriesUiEvent
}

/**
 * One-shot side effects for the Series screen.
 */
sealed interface SeriesUiEffect {
    data class ShowSnackbar(val errorCode: SeriesError) : SeriesUiEffect
}
