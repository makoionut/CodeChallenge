package com.challengeiberia.features.series.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.challengeiberia.features.series.R
import com.challengeiberia.features.series.domain.model.SeriesError
import com.challengeiberia.features.series.presentation.components.SeriesEmptyState
import com.challengeiberia.features.series.presentation.components.SeriesErrorState
import com.challengeiberia.features.series.presentation.components.SeriesFilterChips
import com.challengeiberia.features.series.presentation.components.SeriesLoadingState
import com.challengeiberia.features.series.presentation.components.SeriesListItem
import com.challengeiberia.features.series.presentation.components.SeriesSearchBar
import com.challengeiberia.features.series.presentation.components.TopPopularCarousel

/**
 * Stateful Series screen: collects state, renders Scaffold + PullToRefreshBox.
 */
@Suppress("UnusedParameter")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesScreen(
    viewModel: SeriesViewModel,
    onBackClick: () -> Unit = {},
    onNavigateToSeriesDetails: (Long) -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SeriesUiEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(
                        when (effect.errorCode) {
                            SeriesError.NETWORK -> "Network error"
                            SeriesError.TIMEOUT -> "Timeout"
                            SeriesError.HTTP -> "Server error"
                            SeriesError.UNKNOWN -> "Unexpected error"
                        },
                    )
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // Los insets de sistema ya se aplican en el Scaffold raíz de MainActivity.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.onEvent(SeriesUiEvent.RefreshRequested) },
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            when {
                state.isLoading -> SeriesLoadingState()
                state.error != null && state.catalog.isEmpty() -> SeriesErrorState(
                    onRetryClick = { viewModel.onEvent(SeriesUiEvent.RetryRequested) },
                )
                else -> SeriesContent(
                    state = state,
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                )
            }
        }
    }
}

/**
 * Content shown when the catalog is loaded: search bar, carousel, filter
 * chips and the vertical list (or search results).
 */
@Composable
private fun SeriesContent(
    state: SeriesUiState,
    viewModel: SeriesViewModel,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    val inSearchMode = state.searchResults != null

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.series_screen_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            IconButton(onClick = onToggleTheme) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = stringResource(R.string.series_action_toggle_theme),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SeriesSearchBar(
            query = state.searchQuery,
            isSearching = state.isSearching,
            onQueryChanged = { viewModel.onEvent(SeriesUiEvent.SearchQueryChanged(it)) },
            onSubmitted = { viewModel.onEvent(SeriesUiEvent.SearchSubmitted) },
            onClearClick = { viewModel.onEvent(SeriesUiEvent.ClearSearch) },
            modifier = Modifier.fillMaxWidth(),
        )

        SeriesFilterChips(
            availableGenres = state.availableGenres,
            selectedGenre = state.selectedGenre,
            favoritesOnly = state.favoritesOnly,
            onGenreSelected = { viewModel.onEvent(SeriesUiEvent.GenreFilterSelected(it)) },
            onFavoritesToggled = { viewModel.onEvent(SeriesUiEvent.FavoritesFilterToggled) },
            modifier = Modifier.fillMaxWidth(),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!inSearchMode) {
                item(key = "top_popular_title") {
                    Text(
                        text = stringResource(R.string.series_section_top_popular),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                item(key = "top_popular_carousel") {
                    TopPopularCarousel(
                        shows = state.topPopular,
                        onFavoriteToggled = { viewModel.onEvent(SeriesUiEvent.FavoriteToggled(it)) },
                    )
                }
            }

            when {
                inSearchMode && state.searchResults?.isEmpty() == true ->
                    item(key = "empty_search") { SeriesEmptyState(isSearchEmpty = true) }
                state.visibleShows.isEmpty() ->
                    item(key = "empty_catalog") { SeriesEmptyState(isSearchEmpty = false) }
                else -> {
                    if (!inSearchMode) {
                        item(key = "catalog_title") {
                            Text(
                                text = stringResource(R.string.series_section_catalog),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                    items(
                        items = state.visibleShows,
                        key = { "show_${it.id}" },
                    ) { show ->
                        SeriesListItem(
                            show = show,
                            onFavoriteToggled = { viewModel.onEvent(SeriesUiEvent.FavoriteToggled(it)) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}
