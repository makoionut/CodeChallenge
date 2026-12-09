# Feature Specification: Series Details

## 1. Overview & Scope

- **Module**: `:features:series` (new `details` package set inside the existing feature module; no new Gradle module).
- **Goal**: A detail screen for a single TV series. When the user taps any item of the Series library (vertical list row or carousel card), the app navigates to this screen, which shows the maximum amount of information available for the show from TVmaze, plus the cast. The cast is displayed in a horizontal list where each member's photo is a circle with the name below it. The screen has a title and a back icon.
- **Target Package**: `com.challengeiberia.features.series`
- **Data Provider**: [TVmaze API](https://www.tvmaze.com/api) — public REST API, no API key required.
- **Out of Scope**: Director/crew information (product decision: omitted — TVmaze does not provide a director field on the show record and the crew source is excluded from v1), episode guides, season lists, show editing, favoriting from the detail screen (v1 reuses the favorite state already persisted by the library screen, read-only display).

### 1.1 TVmaze Endpoints Used

| Endpoint | Purpose |
|---|---|
| `GET /shows/{id}` | Full show record: all fields available (name, genres, premiered, ended, status, runtime, average runtime, rating, summary, images, network/webChannel, schedule, language, type, official site, etc.). |
| `GET /shows/{id}/cast` | Cast list: `[{ person: { id, name, image: { medium } }, character: { name } }]`. |

### 1.2 Relevant TVmaze `Show` Fields (detail payload)

Everything the API returns for the show, including fields not used by the library screen: `id`, `name`, `type`, `language`, `genres`, `status`, `runtime`, `averageRuntime`, `premiered`, `ended`, `officialSite`, `schedule`, `rating.average`, `weight`, `network` / `webChannel` (name + country), `summary` (raw HTML), `image.medium` / `image.original`, `updated`.

---

## 2. Requirements & Acceptance Criteria (EARS Syntax)

**Note: All criteria must follow standard EARS clauses:**
- Ubiquitous: The <system> shall <action>.
- Event-driven: When <trigger>, the <system> shall <action>.
- State-driven: While in <state>, the <system> shall <action>.
- Unwanted: If <error/trigger>, then the <system> shall <action>.
- Complex: While in <state>, when <trigger>, the <system> shall <action>.

### 2.1 Navigation

| ID | Requirement |
|---|---|
| REQ-D01 | When the user taps a show in the Series library (vertical list row or carousel card), the system shall navigate to the Series Details screen for that show's id. |
| REQ-D02 | The system shall define the detail destination as `@Serializable data class SeriesDetailsRoute(val seriesId: Long)` in `:core:common/navigation/`, registered in the `:app` NavHost. |
| REQ-D03 | The system shall display a top app bar with the screen title ("Series Details") and an icon-only back button on the left. |
| REQ-D04 | When the user presses the back icon or the system back gesture, the system shall return to the Series library screen preserving its previous state (scroll position, filters, search). |

### 2.2 Show Information

| ID | Requirement |
|---|---|
| REQ-D05 | When the Series Details screen is displayed, the system shall fetch the full show record from `GET /shows/{id}`. |
| REQ-D06 | The system shall display the maximum amount of show information available, including at minimum: hero image (original size, fallback to medium), name, genres, status, premiere date, end date (if present), average rating, language, type, network or web channel (if present), schedule summary, average runtime, official site link (if present), and the full synopsis (HTML stripped to plain text). |
| REQ-D07 | While the show request is executing, the system shall display a loading state (shimmer/skeleton). |
| REQ-D08 | If the show request fails, the system shall display an error state with a retry action. |
| REQ-D09 | When the user taps the retry action, the system shall re-execute the show request. |

### 2.3 Cast

| ID | Requirement |
|---|---|
| REQ-D10 | When the show request succeeds, the system shall fetch the cast from `GET /shows/{id}/cast`. |
| REQ-D11 | The system shall display the cast in a horizontally scrolling list (`LazyRow`), where each cast member is rendered as a circular photo (Coil `AsyncImage`, clipped to a circle, placeholder if no image) with the character or person name below it. |
| REQ-D12 | While the cast request is executing, the system shall keep the already-loaded show information visible (no full-screen blocking). |
| REQ-D13 | If the cast request fails, the system shall hide the cast section and shall not display a full-screen error (the show information remains usable). |

---

## 3. Layer Architecture & Contracts

### 3.1 Domain Layer (Pure Kotlin)

**Models**

```kotlin
data class SeriesDetails(
    val id: Long,
    val name: String,
    val type: String?,
    val language: String?,
    val genres: List<String>,
    val status: String?,
    val premieredDate: String?,      // raw ISO date
    val endedDate: String?,          // raw ISO date, null if still running
    val averageRuntimeMinutes: Int?,
    val rating: Double?,
    val officialSite: String?,
    val networkName: String?,        // network or webChannel name
    val scheduleSummary: String?,    // human-readable, e.g. "Mondays 21:00"
    val summary: String?,            // HTML stripped to plain text
    val heroImageUrl: String?,       // image.original, fallback image.medium
    val posterUrl: String?,          // image.medium
)

data class CastMember(
    val personId: Long,
    val personName: String,
    val characterName: String?,
    val imageUrl: String?,           // person.image.medium
)
```

**Repository Interface** (methods added to the existing `SeriesRepository` contract — single repository for the whole feature)

```kotlin
interface SeriesRepository {
    // ... existing library methods (getCatalog, searchSeries, observeFavorites, toggleFavorite)

    /** Full show record. */
    suspend fun getSeriesDetails(seriesId: Long): Resource<SeriesDetails>

    /** Cast list. */
    suspend fun getCast(seriesId: Long): Resource<List<CastMember>>
}
```

**UseCases**

| UseCase | Signature | Responsibility |
|---|---|---|
| `GetSeriesDetailsUseCase` | `suspend operator fun invoke(seriesId: Long): Resource<SeriesDetails>` | Validate positive id, delegate to `SeriesRepository`. |
| `GetSeriesCastUseCase` | `suspend operator fun invoke(seriesId: Long): Resource<List<CastMember>>` | Delegate to `SeriesRepository`. |

### 3.2 Data Layer

**Repository Implementation**

- `SeriesRepositoryImpl` (existing) extended with `getSeriesDetails` / `getCast` — no separate details repository.

**Data Sources**

- **Remote**: extend the existing Retrofit `SeriesApiService`:
  - `@GET("shows/{id}") suspend fun getShow(@Path("id") id: Long): ShowDetailsDto`
  - `@GET("shows/{id}/cast") suspend fun getShowCast(@Path("id") id: Long): List<CastEntryDto>`

**DTOs & Mappers**

- `ShowDetailsDto` — full TVmaze show shape (superset of the existing `ShowDto`): adds `type`, `language`, `status`, `ended`, `officialSite`, `schedule`, `averageRuntime`, `network`, `webChannel`, nested `ScheduleDto`, `CountryDto`.
- `CastEntryDto(person: PersonDto, character: CharacterDto)`; `PersonDto(id, name, image: ImageDto?)`; `CharacterDto(name)`.
- `ShowDetailsDto.toDomain(): SeriesDetails` — strips HTML from `summary`, maps `network?.name ?: webChannel?.name`, builds `scheduleSummary` from `schedule.days` + `schedule.time`, maps `image.original` with `image.medium` fallback.
- `CastEntryDto.toDomain(): CastMember`.

### 3.3 Presentation Layer (Compose + MVVM)

**ViewModel**

- `SeriesDetailsViewModel : BaseViewModel<SeriesDetailsUiState, SeriesDetailsUiEvent, SeriesDetailsUiEffect>` — receives `seriesId` via Koin parameter injection at navigation time.

**UI State**

```kotlin
data class SeriesDetailsUiState(
    val isLoading: Boolean = false,          // show record loading
    val details: SeriesDetails? = null,
    val cast: List<CastMember> = emptyList(),
    val isCastLoading: Boolean = false,
    val error: SeriesError? = null,          // full-screen error (show record)
)
```

**UI Events**

```kotlin
sealed interface SeriesDetailsUiEvent {
    data object RetryRequested : SeriesDetailsUiEvent
}
```

**UI Effects**

```kotlin
sealed interface SeriesDetailsUiEffect {
    data class ShowSnackbar(val errorCode: SeriesError) : SeriesDetailsUiEffect
}
```

**Navigation Contract**

- **Incoming Navigation Parameters**: `seriesId: Long` — must match `@Serializable data class SeriesDetailsRoute(val seriesId: Long)` in `:core:common/navigation/`.
- **Route Definition**: `SeriesDetailsRoute` (new file next to the existing `SeriesRoute`).
- **Outgoing Callbacks**: `onBackClick: () -> Unit` (wired to `navController.popBackStack()` in the `:app` NavHost).

**Composables**

| Composable | Responsibility |
|---|---|
| `SeriesDetailsScreen` | Stateful screen; collects state, renders Scaffold with top app bar (title + back icon) and content per state. |
| `SeriesDetailsContent` | Scrollable `LazyColumn`/`Column` with hero image, info section, cast row. |
| `SeriesDetailsTopBar` | Top app bar: title "Series Details", icon-only back `IconButton` on the left. |
| `SeriesDetailsHero` | Full-width hero image (original size) with name overlay. |
| `SeriesDetailsInfoSection` | Key/value rows: status, genres, premiere, end, rating, language, type, network, schedule, runtime, official site. |
| `SeriesCastRow` | `LazyRow` of `SeriesCastItem`. |
| `SeriesCastItem` | Circular photo (Coil `AsyncImage`, `CircleShape` clip) with name below. |
| `SeriesDetailsLoadingState` | Shimmer skeleton. |
| `SeriesDetailsErrorState` | Error message + retry button. |

**Visual Design Direction**

- Material 3; hero image with gradient scrim; info as label/value rows using `MaterialTheme.colorScheme`.
- Circular cast photos with subtle border; crossfade on image loading.
- No hardcoded colors or user-facing strings.

---

## 4. Shared Dependencies & Resources

- **Base classes in `:core:common`**: no new base classes required — reuses `Resource<T>`, `BaseViewModel`, `safeApiCall`. New: `SeriesDetailsRoute` in `:core:common/navigation/`.
- **Strings (`features/series/src/main/res/values/strings.xml` + `values-es/`)**:

```xml
<string name="series_details_screen_title">Series Details</string>
<string name="series_details_action_back">Back</string>
<string name="series_details_section_info">Information</string>
<string name="series_details_section_cast">Cast</string>
<string name="series_details_status_label">Status</string>
<string name="series_details_genres_label">Genres</string>
<string name="series_details_premiere_label">Premiere</string>
<string name="series_details_ended_label">Ended</string>
<string name="series_details_rating_label">Rating</string>
<string name="series_details_language_label">Language</string>
<string name="series_details_type_label">Type</string>
<string name="series_details_network_label">Network</string>
<string name="series_details_schedule_label">Schedule</string>
<string name="series_details_runtime_label">Average runtime</string>
<string name="series_details_official_site_label">Official site</string>
<string name="series_details_error_network">Could not load the series details. Check your connection and try again.</string>
```

- **Module dependencies**: unchanged — the feature already has Retrofit, Coil, Koin, and the compose/common bundles.

---

## 5. Unit Test Matrix

- **`GetSeriesDetailsUseCaseTest`**:
  - `given invalid (non-positive) id when invoke then emits Error without calling repository`
  - `given repository returns Success when invoke then returns details`
- **`SeriesRepositoryImplTest`** (details cases merged into the existing library repository test):
  - `given remote success when getSeriesDetails then maps all fields (HTML stripped, network fallback to webChannel, hero fallback to medium)`
  - `given remote failure when getSeriesDetails then emits Error`
- **`SeriesDetailsViewModelTest`** (Turbine):
  - `given initial state when screen starts then state becomes Loading then Success with details`
  - `given show success and cast failure when load completes then details visible, cast empty, no full-screen error`
  - `given show failure when load completes then error state with retry`
  - `given error state when RetryRequested then loading then success`

---

> **HUMAN GATE — STOP**: This specification is drafted and requires user review and approval before proceeding to the PLANNER mode (implementation plan) or IMPLEMENTER mode (coding).
