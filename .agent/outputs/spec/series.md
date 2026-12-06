# Feature Specification: Series Library

## 1. Overview & Scope

- **Module**: `:features:series`
- **Goal**: A professional, visually dynamic TV series library screen. It exposes a horizontally scrolling "Top 7 Popular Shows" carousel, a vertical catalog list with posters and synopses, quick filters (category / favorites), a search bar with cancellable requests and a 5-minute per-query response cache, favorite toggling per show, and pull-to-refresh.
- **Target Package**: `com.challengeiberia.features.series`
- **Data Provider**: [TVmaze API](https://www.tvmaze.com/api) — public REST API, **no API key required** (rate-limited to ~20 requests / 10s per IP). No `secrets.properties` entries are needed for this feature.
- **Out of Scope**: Show detail screen, episode guides, cast/crew, user accounts/sync, pagination of the vertical catalog (first page only in v1).

### 1.1 TVmaze Endpoints Used

| Endpoint | Purpose |
|---|---|
| `GET /search/shows?q={query}` | Search shows by free-text query. Returns `[{ score, show }]`. |
| `GET /shows?page=0` | Full show catalog (250 shows/page). Used for the vertical list and to derive the Top 7 popular carousel. |

> Note: TVmaze has no "popularity" endpoint. The Top 7 carousel shall be derived from the catalog page ordered by `rating.average` (descending), skipping shows without a rating. This derivation is a documented product decision.

### 1.2 Relevant TVmaze `Show` Fields

`id`, `name`, `genres: [String]`, `premiered: String?` (ISO date), `rating.average: Double?`, `summary: String?` (raw HTML), `image.medium: String?`, `image.original: String?`.

---

## 2. Requirements & Acceptance Criteria (EARS Syntax)

### 2.1 Catalog & Top 7 Carousel

| ID | Requirement |
|---|---|
| REQ-01 | The system shall load the show catalog from TVmaze (`GET /shows?page=0`) when the Series screen is displayed for the first time. |
| REQ-02 | The system shall display a horizontally scrolling carousel with exactly the top 7 shows ordered by `rating.average` descending, skipping shows with no rating. |
| REQ-03 | The system shall display, on each carousel card, the favorite toggle in the **top-right** corner and the show details (first genre, publication year, rating) in the **bottom-left** corner. |
| REQ-04 | The system shall display the remaining shows (all catalog shows not in the Top 7) in a vertical list, with the poster on the left side and the details (name, genre, year, rating, brief synopsis) on the right side. |
| REQ-05 | When the catalog request fails, the system shall display an error state with a retry action and shall keep the previously loaded content visible if any exists. |
| REQ-06 | While the catalog is loading, the system shall display skeleton/shimmer placeholders for the carousel and the vertical list. |

### 2.2 Favorites

| ID | Requirement |
|---|---|
| REQ-07 | The system shall allow toggling the favorite state of any show from both the carousel cards and the vertical list rows. |
| REQ-08 | When a show's favorite state is toggled, the system shall persist it locally (Room) and reflect the new state immediately in the UI (optimistic update). |
| REQ-09 | If the favorite persistence fails, the system shall revert the optimistic UI update and emit an error effect. |
| REQ-10 | While the "Favorites" quick filter is active, the system shall display only favorited shows in the vertical list. |

### 2.3 Search

| ID | Requirement |
|---|---|
| REQ-11 | The system shall display a search bar at the top of the screen, below the screen title. |
| REQ-12 | When the user submits or types a query, the system shall debounce the request by 400 ms before executing it. |
| REQ-13 | When a new search is started while a previous search request is still in flight, the system shall cancel the in-flight request (structured concurrency / `Job` cancellation) and discard any result from the previous query. |
| REQ-14 | If a search request is cancelled, the system shall not render any partial result of the cancelled query. |
| REQ-15 | The system shall store search results in a per-query cache with a **5-minute** time-to-live. |
| REQ-16 | If a valid (non-expired) cached result exists for the query, the system shall return it without performing a network call. |
| REQ-17 | If the cached result has expired, the system shall fetch the data from the network and update the cache with the new response and timestamp. |
| REQ-18 | While a search is executing, the system shall display a loading indicator in/next to the search bar. |
| REQ-19 | If a search returns no matches, the system shall display an empty-results state. |
| REQ-20 | If a search request fails, the system shall display an error state for the search section and shall not modify the cache. |

### 2.4 Quick Filters

| ID | Requirement |
|---|---|
| REQ-21 | The system shall display quick filter chips for categories (derived from the union of `genres` present in the loaded catalog) and for "Favorites". |
| REQ-22 | When a category chip is selected, the system shall filter the vertical list to shows containing that genre. |
| REQ-23 | When the "Favorites" chip is selected, the system shall filter the vertical list to favorited shows (see REQ-10). |
| REQ-24 | The system shall allow combining one category filter with the favorites filter. |
| REQ-25 | When a filter combination produces no results, the system shall display an empty-filtered state. |

### 2.5 Pull-to-Refresh

| ID | Requirement |
|---|---|
| REQ-26 | When the user swipes down on the screen, the system shall trigger a refresh of the catalog (and clear/refresh the visible search state if a query is active). |
| REQ-27 | While refreshing, the system shall display the pull-to-refresh indicator and keep current content visible. |
| REQ-28 | If the refresh fails, the system shall stop the indicator, keep the current content, and emit an error effect (snackbar). |

### 2.6 Screen Layout & Theming

| ID | Requirement |
|---|---|
| REQ-29 | The system shall display a screen title ("Series") at the top of the screen, with an icon-only theme toggle button aligned to the right of the title. |
| REQ-30 | When the theme toggle button is pressed, the system shall switch the app theme between light and dark, and the status bar icon style shall react to the selected theme (dark icons on light theme, light icons on dark theme). |
| REQ-31 | The system shall render the search bar and the filter chips in a fixed container above the scrollable content; the scroll shall apply to the whole screen content (title, carousel, catalog) while the search bar and chips remain anchored. |
| REQ-32 | The system shall display the filter chips row directly below the search bar, limited to a maximum of 7 genre chips plus the "Favorites" chip. |
| REQ-33 | The system shall apply system bar insets only once (at the root Scaffold in `:app`); nested Scaffolds shall not re-apply them, to avoid duplicated top spacing. |

---

## 3. Layer Architecture & Contracts

### 3.1 Domain Layer (Pure Kotlin)

**Models**

```kotlin
data class Series(
    val id: Long,
    val name: String,
    val genres: List<String>,
    val premieredYear: Int?,        // derived from TVmaze "premiered"
    val rating: Double?,            // TVmaze rating.average
    val summary: String?,           // HTML stripped to plain text
    val posterUrl: String?,         // image.medium
    val isFavorite: Boolean = false,
)
```

**Repository Interface**

```kotlin
interface SeriesRepository {
    /** Full catalog (page 0). Emits Resource states. */
    suspend fun getCatalog(): Resource<List<Series>>

    /** Search by query. Results are cached per query with 5-minute TTL. */
    suspend fun searchSeries(query: String): Resource<List<Series>>

    /** Observe favorites as a cold Flow from the local data source. */
    fun observeFavorites(): Flow<Set<Long>>

    /** Toggle favorite for a show. Returns the new state. */
    suspend fun toggleFavorite(seriesId: Long): Resource<Boolean>
}
```

**UseCases**

| UseCase | Signature | Responsibility |
|---|---|---|
| `GetCatalogUseCase` | `operator fun invoke(): Flow<Resource<List<Series>>>` | Expose catalog + merge favorite ids. |
| `GetTopPopularUseCase` | `operator fun invoke(catalog: List<Series>): List<Series>` | Derive Top 7 by rating desc (pure function, testable). |
| `SearchSeriesUseCase` | `operator fun invoke(query: String): Flow<Resource<List<Series>>>` | Validate non-blank query, delegate to repository (cache-aware). |
| `ToggleFavoriteUseCase` | `suspend operator fun invoke(seriesId: Long): Resource<Boolean>` | Persist favorite toggle. |
| `ObserveFavoritesUseCase` | `operator fun invoke(): Flow<Set<Long>>` | Expose favorite ids stream. |

> Cancellation of in-flight searches is orchestrated at the ViewModel layer (cancelling the previous `Job` before launching a new one); the repository/use case remain single-shot suspend calls so cancellation propagates naturally through structured concurrency.

### 3.2 Data Layer

**Repository Implementation**

- `SeriesRepositoryImpl(seriesRemoteDataSource, seriesLocalDataSource, searchCache, dispatchers)` : `SeriesRepository`

**Data Sources**

- **Remote**: `SeriesApiService` (Retrofit)
  - `@GET("search/shows") suspend fun searchShows(@Query("q") query: String): List<SearchShowDto>`
  - `@GET("shows") suspend fun getShows(@Query("page") page: Int): List<ShowDto>`
- **Local (Room)**: `SeriesDao` + `SeriesDatabase`
  - `favorite_series` table: `seriesId: Long (PK)`, `name`, `posterUrl`, `toggledAt: Long`
  - `fun observeFavoriteIds(): Flow<Set<Long>>`, `suspend fun addFavorite(entity)`, `suspend fun removeFavorite(seriesId)`
- **Search Cache**: `SearchResultCache` (in-memory, injected)
  - `data class CacheEntry(val query: String, val results: List<Series>, val cachedAt: Long)`
  - `fun get(query: String, now: Long): List<Series>?` — returns null if absent or older than `CACHE_TTL_MS = 5 * 60 * 1000`
  - `fun put(query: String, results: List<Series>, now: Long)`
  - Time is injected (`now: Long` parameter or a `Clock` abstraction) so TTL expiry is unit-testable.

**DTOs & Mappers**

- `ShowDto` (mirrors TVmaze `Show` JSON), `SearchShowDto(score: Double, show: ShowDto)`, nested `RatingDto`, `ImageDto`.
- `ShowDto.toDomain(): Series` — strips HTML tags from `summary` (regex-based sanitizer), parses `premiered` year, maps `image.medium`.
- `SearchShowDto.toDomain(): Series = show.toDomain()`.

### 3.3 Presentation Layer (Compose + MVVM)

**ViewModel**

- `SeriesViewModel : BaseViewModel<SeriesUiState, SeriesUiEvent, SeriesUiEffect>`

**UI State**

```kotlin
data class SeriesUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val topPopular: List<Series> = emptyList(),      // max 7
    val catalog: List<Series> = emptyList(),         // vertical list source
    val visibleShows: List<Series> = emptyList(),    // after filters applied
    val availableGenres: List<String> = emptyList(), // for filter chips
    val selectedGenre: String? = null,
    val favoritesOnly: Boolean = false,
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val searchResults: List<Series>? = null,         // null = not in search mode
    val error: SeriesError? = null,                  // domain error codes, mapped to strings in UI
)
```

**UI Events**

```kotlin
sealed interface SeriesUiEvent {
    data class SearchQueryChanged(val query: String) : SeriesUiEvent
    data object SearchSubmitted : SeriesUiEvent
    data object ClearSearch : SeriesUiEvent
    data class GenreFilterSelected(val genre: String?) : SeriesUiEvent
    data object FavoritesFilterToggled : SeriesUiEvent
    data class FavoriteToggled(val seriesId: Long) : SeriesUiEvent
    data object RefreshRequested : SeriesUiEvent
    data object RetryRequested : SeriesUiEvent
}
```

**Effects**

```kotlin
sealed interface SeriesUiEffect {
    data class ShowSnackbar(val errorCode: SeriesError) : SeriesUiEffect
}
```

**Navigation Contract**

- **Incoming Navigation Parameters**: none (root-level library screen).
- **Route Definition**: `@Serializable object SeriesRoute` in `:core:common/navigation/` (global route, registered in the `:app` NavHost).
- **Outgoing Callbacks**: `onBackClick: () -> Unit` (not used in v1, reserved), `onNavigateToSeriesDetails: (seriesId: Long) -> Unit` (reserved for the future detail screen; not wired in v1), `isDarkTheme: Boolean` (current app theme state, owned by `MainActivity`), `onToggleTheme: () -> Unit` (switches app theme between light and dark).

**Composables**

| Composable | Responsibility |
|---|---|
| `SeriesScreen` | Stateful screen; collects state, renders Scaffold (with zeroed `contentWindowInsets`; system insets are applied at the root Scaffold in `:app`) + PullToRefreshBox. Receives `isDarkTheme` and `onToggleTheme`. |
| `SeriesSearchBar` | M3 `OutlinedTextField` with clear action and search progress indicator; rendered in the fixed top container. |
| `TopPopularCarousel` | `LazyRow` of `TopPopularCard` (7 items). |
| `TopPopularCard` | Poster background, favorite `IconButton` top-right, details overlay (genre · year · rating) bottom-left. |
| `SeriesFilterChips` | `LazyRow` of M3 `FilterChip` for genres (max 7 via `MAX_GENRE_CHIPS`) + favorites toggle chip; rendered in the fixed top container. |
| `SeriesVerticalList` | `LazyColumn` of `SeriesListItem`. |
| `SeriesListItem` | Poster left (Coil `AsyncImage`), details right: name, genre, year, rating, 2–3 line synopsis (`maxLines` + ellipsis). |
| `SeriesLoadingState` | Shimmer skeletons for carousel + list. |
| `SeriesErrorState` | Error illustration/message + retry button. |
| `SeriesEmptyState` | Empty results / empty filtered state. |

**Screen Structure (layout)**

- `MainActivity` owns the theme state (`isDarkTheme`, initialized from `isSystemInDarkTheme()`), applies `ChallengeIberiaTheme(darkTheme = ...)` and calls `enableEdgeToEdge` with a `SystemBarStyle` that reacts to the app theme so status bar icons stay legible on both themes.
- `SeriesContent` layout: fixed `Column` with [title row ("Series" + theme toggle `IconButton`), `SeriesSearchBar`, `SeriesFilterChips`] followed by a `LazyColumn` with the scrollable content (Top popular section, carousel, catalog section, catalog items). No `stickyHeader` logic is used.

**Visual Design Direction (dynamic & striking)**

- Material 3 with dynamic color support; bold hero-style carousel cards with gradient scrim overlays for text legibility.
- Rating badge with star icon; genre/year as small caption chips.
- Smooth item animations (`animateItem`) on list filtering; crossfade on poster loading.
- Typography from `:core:resources` design system; no hardcoded colors — use `MaterialTheme.colorScheme`.

---

## 4. Shared Dependencies & Resources

### 4.1 Base classes in `:core:common`

- `Resource<T>` — already the project standard; verify it exists before implementation (currently only referenced in rules). If missing, create it in `:core:common` as a shared abstraction (Success / Error / Loading).
- `BaseViewModel<State, Event, Effect>` — same as above; required contract for `SeriesViewModel`.
- `@Serializable object SeriesRoute` — new global navigation route in `:core:common/navigation/`.
- No new generic extensions required.

### 4.2 Module dependencies (`:features:series/build.gradle.kts`)

- `libs.bundles.common`, `libs.bundles.compose`, `libs.bundles.koin`, `libs.bundles.test`
- `:core:common`, `:core:resources`
- `retrofit-core`, `retrofit-converter-gson`, `okhttp-logging` (network)
- `room-runtime`, `room-ktx`, `room-compiler` (KSP) (favorites persistence)
- `coil-compose` (posters)

### 4.3 Strings (`features/series/src/main/res/values/strings.xml`)

Primary language English, second Spanish (`values-es/strings.xml`).

```xml
<string name="series_title_library">Series Library</string>
<string name="series_screen_title">Series</string>
<string name="series_action_toggle_theme">Toggle theme</string>
<string name="series_search_hint">Search series…</string>
<string name="series_filter_favorites">Favorites</string>
<string name="series_section_top_popular">Top 7 Popular</string>
<string name="series_section_catalog">All Series</string>
<string name="series_error_network">Something went wrong. Check your connection and try again.</string>
<string name="series_error_empty_search">No series found for your search.</string>
<string name="series_error_empty_filters">No series match the selected filters.</string>
<string name="series_action_retry">Retry</string>
<string name="series_action_clear_search">Clear search</string>
<string name="series_rating_accessibility">Rating %1$s</string>
<string name="series_favorite_accessibility">Toggle favorite for %1$s</string>
```

### 4.4 Koin DI (`features/series/di/SeriesModule.kt`)

- `single { SeriesApiService }` via Retrofit builder, `single { SeriesDatabase / SeriesDao }`, `single { SearchResultCache }`, `single<SeriesRepository> { SeriesRepositoryImpl(...) }`, `factory { GetCatalogUseCase(...) }`, `factory { SearchSeriesUseCase(...) }`, `factory { ToggleFavoriteUseCase(...) }`, `viewModel { SeriesViewModel(...) }`.

---

## 5. Unit Test Matrix

### `GetTopPopularUseCaseTest`
- `given catalog with 10 shows (2 unrated) when invoke then returns 7 shows ordered by rating desc, unrated excluded`
- `given catalog with fewer than 7 rated shows when invoke then returns all rated shows`

### `SearchResultCacheTest`
- `given entry cached 4 minutes ago when get then returns cached results`
- `given entry cached 6 minutes ago when get then returns null (expired)`
- `given no entry for query when get then returns null`
- `given put called twice for same query when get then returns latest results and timestamp`

### `SearchSeriesUseCaseTest`
- `given blank query when invoke then emits Error without calling repository`
- `given repository returns Success when invoke then emits Loading then Success`

### `SeriesRepositoryImplTest`
- `given valid cached result (non-expired) when searchSeries then returns cache and remote data source is NOT called`
- `given expired cached result when searchSeries then calls remote, returns network data, and updates cache`
- `given no cached result when searchSeries then calls remote and stores result in cache`
- `given remote failure when searchSeries then emits Error and cache is unchanged`
- `given toggleFavorite when called then adds/removes row in local data source`

### `SeriesViewModelTest` (Turbine)
- `given initial state when screen starts then state becomes Loading then Success with topPopular (7) and catalog`
- `given search in flight when SearchQueryChanged with new query then previous search job is cancelled and no stale results are emitted`
- `given debounced query when results arrive then state.searchResults matches the latest query only`
- `given FavoriteToggled when event then state reflects new favorite immediately (optimistic)`
- `given favoritesOnly active when FavoritesFilterToggled then visibleShows contains only favorited shows`
- `given RefreshRequested when refresh fails then isRefreshing becomes false and ShowSnackbar effect is emitted`
- `given GenreFilterSelected when genre chosen then visibleShows is filtered by that genre`

---

## 6. Verification Protocol (for the implementation phase)

- `./gradlew spotlessApply detekt testDebugUnitTest` must pass.
- Manual smoke test: search twice quickly (second must cancel first), airplane-mode search (error state), favorite toggle persistence across process death, pull-to-refresh, theme toggle (status bar icons must stay legible on both themes), scroll behavior (search bar and chips must remain anchored while the content scrolls).

---

> **HUMAN GATE — STOP**: This specification is drafted and requires user review and approval before proceeding to the PLANNER mode (implementation plan) or IMPLEMENTER mode (coding).
