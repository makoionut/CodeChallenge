# Project State & Memory

## Current Milestone
- **Series Details feature — IMPLEMENTED** (spec `.agent/outputs/spec/series_details.md`, plan `.agent/outputs/plans/series_details.md`).
- **Series Library feature (v1) — IMPLEMENTED** (spec `.agent/outputs/spec/series.md`, plan `.agent/outputs/plans/series.md`).

## Active Modules & Implementations
- `:core:common` — shared base abstractions: `Resource<T>` (Success/Error/Loading), `BaseViewModel<State, Event, Effect>` (StateFlow + SharedFlow effects), `safeApiCall` network wrapper with `NetworkErrorCodes` (incl. `INVALID_SERIES_ID`), `@Serializable object SeriesRoute` + `@Serializable data class SeriesDetailsRoute(val seriesId: Long)` (global navigation routes).
- `:features:series` — Series Details (MVVM + MVI-style contract):
  - Domain: `SeriesDetails`, `CastMember`, `SeriesRepository` extended with `getSeriesDetails`/`getCast` (single repository for library + details), `GetSeriesDetailsUseCase` (id validation), `GetSeriesCastUseCase`.
  - Data: `ShowDetailsDto`/`CastEntryDto` + mappers (HTML strip, network→webChannel fallback, schedule summary, hero fallback to medium), Retrofit `getShow`/`getShowCast`, `SeriesRepositoryImpl` extended (safeApiCall).
  - Presentation: `presentation/viewmodel/SeriesDetailsViewModel` (parallel show+cast load, non-blocking cast failure, retry, Koin parameter injection), `SeriesDetailsScreen` + top bar (title + back icon), hero, info section, cast row (circular photos + name below), loading/error states.
  - Navigation: tapping any library item (list row or carousel card) navigates to `SeriesDetailsRoute(seriesId)`; back preserves library state.
- `:features:series` — full feature module (MVVM + MVI-style contract):
  - Domain: `Series`, `SeriesError`, `SeriesRepository`, 5 use cases (`GetCatalog`, `GetTopPopular`, `SearchSeries`, `ToggleFavorite`, `ObserveFavorites`).
  - Data: Retrofit `SeriesApiService` (TVmaze, no API key), Room `SeriesDatabase`/`SeriesDao` (`favorite_series`, v2 — stores full series snapshot: name, poster, genres, year, rating, summary; `fallbackToDestructiveMigration` since v1 rows held no recoverable data), `SearchResultCache` (5-min TTL, injectable clock), `SeriesRepositoryImpl` (cache-aware search). Favorites persist the complete `Series` snapshot and `observeFavorites()` emits `List<Series>` from Room, so the favorites-only view renders independently of catalog/search results.
  - Presentation: `presentation/viewmodel/SeriesViewModel` (400 ms debounced search with Job cancellation, genre + favoritesOnly filters, optimistic favorite toggle with revert), `SeriesScreen` + 8 sub-composables (M3, Coil, shimmer skeletons, pull-to-refresh).
  - DI: `seriesModule` (Koin) registered in `ChallengeIberiaApplication`.
- `:app` — `AppNavHost` start destination = `SeriesRoute`; `HomePlaceholderScreen`, `Screen.kt` and `home_placeholder_message` fully removed.

## Recent Architectural Changes
- ViewModels live in `presentation/viewmodel/` (package `...presentation.viewmodel`), screens/contracts stay in `presentation/`. New ViewModels must be created in that folder.
- Replaced `LocalContext.current` with configuration-aware `stringResource` and `rememberUpdatedState` in [SeriesDetailsScreen.kt](file:///Users/john.arboleda/Development/Android/Challenge/ChallengeIberia/features/series/src/main/java/com/challengeiberia/features/series/presentation/screen/SeriesDetailsScreen.kt) to resolve configuration-awareness lint warnings.

## Pending
- Future: catalog pagination (v1 = page 0 only).
- Manual smoke test on device/emulator: double-search cancellation, airplane-mode error, favorite persistence across process death, pull-to-refresh; details: navigate from list row and carousel card, back preserves library state, airplane-mode error + retry, cast member without image shows placeholder.

## Verification
- `./gradlew spotlessApply detekt testDebugUnitTest assembleDebug` — BUILD SUCCESSFUL (2026-12-06): 34 unit tests green (4 BaseViewModel + 2 GetTopPopular + 4 SearchResultCache + 2 SearchSeries + 6 Repository + 9 ViewModel/Turbine + 3 GetSeriesDetails + 4 SeriesDetailsRepository + 4 SeriesDetailsViewModel), detekt clean, spotless clean, debug APK assembled.
- Requires JDK 17 (daemon pinned via `gradle/gradle-daemon-jvm.properties`).
