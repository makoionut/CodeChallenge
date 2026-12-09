package com.challengeiberia.features.series.presentation.viewmodels

import com.challengeiberia.core.common.base.BaseViewModel
import com.challengeiberia.core.common.model.Resource
import com.challengeiberia.core.common.network.ApiLogger
import com.challengeiberia.features.series.domain.model.Series
import com.challengeiberia.features.series.domain.model.SeriesError
import com.challengeiberia.features.series.domain.usecase.GetCatalogUseCase
import com.challengeiberia.features.series.domain.usecase.GetTopPopularUseCase
import com.challengeiberia.features.series.domain.usecase.ObserveFavoritesUseCase
import com.challengeiberia.features.series.domain.usecase.SearchSeriesUseCase
import com.challengeiberia.features.series.domain.usecase.ToggleFavoriteUseCase
import com.challengeiberia.features.series.presentation.contracts.SeriesUiEffect
import com.challengeiberia.features.series.presentation.contracts.SeriesUiEvent
import com.challengeiberia.features.series.presentation.contracts.SeriesUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicLong
import kotlin.time.Duration.Companion.milliseconds

/**
 * Presentation ViewModel for the Series screen.
 *
 * Responsibilities:
 * - initial catalog load (top popular + vertical list),
 * - debounced (400 ms) search with cancellation of in-flight searches,
 * - genre + favorites-only filters,
 * - optimistic favorite toggle with revert on failure,
 * - refresh and retry handling with error-code mapping.
 */
@Suppress("TooManyFunctions")
class SeriesViewModel(
    private val getCatalogUseCase: GetCatalogUseCase,
    private val getTopPopularUseCase: GetTopPopularUseCase,
    private val searchSeriesUseCase: SearchSeriesUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val observeFavoritesUseCase: ObserveFavoritesUseCase,
) : BaseViewModel<SeriesUiState, SeriesUiEvent, SeriesUiEffect>(SeriesUiState()) {

    private var searchJob: Job? = null
    private val searchSequence = AtomicLong(0)

    init {
        loadCatalog()
        observeFavorites()
    }

    /** Keeps `favorites` (and the favorites-only view) in sync with Room. */
    private fun observeFavorites() {
        launch {
            observeFavoritesUseCase().collect { favorites ->
                setState { copy(favorites = favorites) }
                applyFilters()
            }
        }
    }

    override fun handleEvent(event: SeriesUiEvent) {
        when (event) {
            is SeriesUiEvent.SearchQueryChanged -> onSearchQueryChanged(event.query)
            SeriesUiEvent.SearchSubmitted -> onSearchSubmitted()
            SeriesUiEvent.ClearSearch -> onClearSearch()
            is SeriesUiEvent.GenreFilterSelected -> onGenreFilterSelected(event.genre)
            SeriesUiEvent.FavoritesFilterToggled -> onFavoritesFilterToggled()
            is SeriesUiEvent.FavoriteToggled -> onFavoriteToggled(event.series)
            SeriesUiEvent.RefreshRequested -> onRefreshRequested()
            SeriesUiEvent.RetryRequested -> loadCatalog()
        }
    }

    // region Catalog

    @Suppress("TooGenericExceptionCaught")
    private fun loadCatalog() {
        setState { copy(isLoading = true, error = null) }
        launch {
            try {
                getCatalogUseCase().collect { resource ->
                    when (resource) {
                        is Resource.Success -> {
                            val catalog = resource.data
                            setState {
                                copy(
                                    isLoading = false,
                                    topPopular = getTopPopularUseCase(catalog),
                                    catalog = catalog,
                                    availableGenres = catalog.flatMap { it.genres }.distinct().sorted(),
                                    error = null,
                                )
                            }
                            applyFilters()
                        }
                        is Resource.Error -> setState {
                            copy(
                                isLoading = false,
                                error = mapCodeToError(resource.code),
                            )
                        }
                        Resource.Loading -> Unit
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                ApiLogger.d("CATALOG FAILED <- unexpected error: ${e.message}")
                setState { copy(isLoading = false, error = SeriesError.UNKNOWN) }
            }
        }
    }

    // endregion

    // region Search

    private fun onSearchQueryChanged(query: String) {
        setState { copy(searchQuery = query) }
        if (query.isBlank()) {
            if (searchJob?.isActive == true) {
                ApiLogger.d("SEARCH CANCELLED (query cleared), job=${searchJob.hashCode()}")
            }
            searchJob?.cancel()
            setState { copy(isSearching = false, searchResults = null) }
            return
        }
        scheduleSearch()
    }

    private fun onSearchSubmitted() {
        if (searchJob?.isActive == true) {
            ApiLogger.d("SEARCH CANCELLED (search submitted), job=${searchJob.hashCode()}")
        }
        searchJob?.cancel()
        val query = currentState.searchQuery
        if (query.isNotBlank()) {
            executeSearch(query)
        }
    }

    private fun scheduleSearch() {
        if (searchJob?.isActive == true) {
            ApiLogger.d("SEARCH CANCELLED (debounced by new keystroke), job=${searchJob.hashCode()}")
        }
        searchJob?.cancel()
        val query = currentState.searchQuery
        val token = searchSequence.incrementAndGet()
        searchJob = launch {
            delay(SEARCH_DEBOUNCE_MS.milliseconds)
            executeSearch(query, token)
        }
    }

    private fun executeSearch(query: String, token: Long = searchSequence.incrementAndGet()) {
        setState { copy(isSearching = true) }
        ApiLogger.d("SEARCH START -> query=\"$query\", token=$token")
        // Track the collection job so a new query cancels the in-flight one;
        // otherwise every keystroke fires its own remote call.
        searchJob = launch {
            searchSeriesUseCase(query).collect { resource ->
                // Discard results from a superseded query.
                if (token != searchSequence.get()) {
                    ApiLogger.d("SEARCH DISCARDED (superseded) query=\"$query\", token=$token")
                    return@collect
                }
                when (resource) {
                    is Resource.Success -> setState {
                        copy(isSearching = false, searchResults = resource.data)
                    }
                    is Resource.Error -> setState {
                        copy(
                            isSearching = false,
                            searchResults = emptyList(),
                            error = mapCodeToError(resource.code),
                        )
                    }
                    Resource.Loading -> Unit
                }
                if (resource !is Resource.Loading) applyFilters()
            }
        }
    }

    private fun onClearSearch() {
        if (searchJob?.isActive == true) {
            ApiLogger.d("SEARCH CANCELLED (search cleared), job=${searchJob.hashCode()}")
        }
        searchJob?.cancel()
        setState { copy(searchQuery = "", isSearching = false, searchResults = null) }
        // Restore the catalog view after clearing the search.
        loadCatalog()
    }

    // endregion

    // region Filters

    private fun onGenreFilterSelected(genre: String?) {
        setState { copy(selectedGenre = genre) }
        applyFilters()
    }

    private fun onFavoritesFilterToggled() {
        setState { copy(favoritesOnly = !currentState.favoritesOnly) }
        applyFilters()
    }

    private fun applyFilters() {
        val state = currentState
        val visible = if (state.favoritesOnly) {
            // Favorites come from Room, so they render even if the catalog
            // or search results are empty or stale.
            state.favorites
        } else {
            val source = state.searchResults ?: state.catalog
            source.filter { if (state.selectedGenre != null) state.selectedGenre in it.genres else true }
        }
        setState { copy(visibleShows = visible) }
    }

    // endregion

    // region Favorites

    private fun onFavoriteToggled(series: Series) {
        val seriesId = series.id
        // Optimistic update across topPopular, catalog and searchResults.
        setState {
            fun toggle(list: List<Series>) = list.map {
                if (it.id == seriesId) it.copy(isFavorite = !it.isFavorite) else it
            }
            copy(
                topPopular = toggle(topPopular),
                catalog = toggle(catalog),
                searchResults = searchResults?.let(::toggle),
            )
        }
        applyFilters()
        launch {
            when (toggleFavoriteUseCase(series)) {
                is Resource.Success -> Unit
                is Resource.Error -> {
                    revertFavorite(seriesId)
                    emitEffect(SeriesUiEffect.ShowSnackbar(SeriesError.UNKNOWN))
                }
                Resource.Loading -> Unit
            }
        }
    }

    private fun revertFavorite(seriesId: Long) {
        setState {
            fun toggle(list: List<Series>) = list.map {
                if (it.id == seriesId) it.copy(isFavorite = !it.isFavorite) else it
            }
            copy(
                topPopular = toggle(topPopular),
                catalog = toggle(catalog),
                searchResults = searchResults?.let(::toggle),
            )
        }
        applyFilters()
    }

    // endregion

    // region Refresh / Retry

    private fun onRefreshRequested() {
        setState { copy(isRefreshing = true) }
        launch {
            getCatalogUseCase().collect { resource ->
                when (resource) {
                    is Resource.Success -> {
                        val catalog = resource.data
                        setState {
                            copy(
                                isRefreshing = false,
                                topPopular = getTopPopularUseCase(catalog),
                                catalog = catalog,
                                availableGenres = catalog.flatMap { it.genres }.distinct().sorted(),
                            )
                        }
                        applyFilters()
                    }
                    is Resource.Error -> setState {
                        copy(isRefreshing = false)
                    }
                    Resource.Loading -> Unit
                }
            }
        }
    }

    // endregion

    private fun mapCodeToError(code: Int): SeriesError = when (code) {
        1001 -> SeriesError.NETWORK
        1002 -> SeriesError.TIMEOUT
        1003 -> SeriesError.HTTP
        else -> SeriesError.UNKNOWN
    }

    companion object {
        const val SEARCH_DEBOUNCE_MS = 500L
    }
}
