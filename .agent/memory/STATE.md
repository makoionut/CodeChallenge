# Project State & Memory

## Current Milestone
- **Series Library feature (v1) — IMPLEMENTED** (spec `.agent/outputs/spec/series.md`, plan `.agent/outputs/plans/series.md`).

## Active Modules & Implementations
- `:core:common` — shared base abstractions: `Resource<T>` (Success/Error/Loading), `BaseViewModel<State, Event, Effect>` (StateFlow + SharedFlow effects), `safeApiCall` network wrapper with `NetworkErrorCodes`, `@Serializable object SeriesRoute` (global navigation route).
- `:features:series` — full feature module (MVVM + MVI-style contract):
  - Domain: `Series`, `SeriesError`, `SeriesRepository`, 5 use cases (`GetCatalog`, `GetTopPopular`, `SearchSeries`, `ToggleFavorite`, `ObserveFavorites`).
  - Data: Retrofit `SeriesApiService` (TVmaze, no API key), Room `SeriesDatabase`/`SeriesDao` (`favorite_series`), `SearchResultCache` (5-min TTL, injectable clock), `SeriesRepositoryImpl` (cache-aware search).
  - Presentation: `SeriesViewModel` (400 ms debounced search with Job cancellation, genre + favoritesOnly filters, optimistic favorite toggle with revert), `SeriesScreen` + 8 sub-composables (M3, Coil, shimmer skeletons, pull-to-refresh).
  - DI: `seriesModule` (Koin) registered in `ChallengeIberiaApplication`.
- `:app` — `AppNavHost` start destination = `SeriesRoute`; `HomePlaceholderScreen`, `Screen.kt` and `home_placeholder_message` fully removed.

## Recent Architectural Changes

## Pending
- Future: Series detail screen (`onNavigateToSeriesDetails` reserved, not wired in v1), catalog pagination (v1 = page 0 only).
- Manual smoke test on device/emulator: double-search cancellation, airplane-mode error, favorite persistence across process death, pull-to-refresh.

## Verification
- `./gradlew spotlessApply detekt testDebugUnitTest assembleDebug` — BUILD SUCCESSFUL (2026-12-06): 23 unit tests green (4 BaseViewModel + 2 GetTopPopular + 4 SearchResultCache + 2 SearchSeries + 6 Repository + 9 ViewModel/Turbine), detekt clean, spotless clean, debug APK assembled.
- Requires JDK 17 (daemon pinned via `gradle/gradle-daemon-jvm.properties`).
