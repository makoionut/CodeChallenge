# Implementation Plan: Series Library

## 1. Inputs

- **Approved Spec**: `.agent/outputs/spec/series.md`
- **Spec Approval**: 2026-12-06 — the user approved the spec in writing during this conversation ("spec aprobada").
- **Module**: `:features:series`
- **Current Project State (2026-12-06)**:
  - The former `:features:sample` module has been removed; no feature modules exist yet.
  - `:app` currently hosts a temporary `HomePlaceholderScreen` as the NavHost start destination (`Screen.Home`), to be replaced by the Series screen.
  - `:core:common` contains only example test files — `Resource<T>`, `BaseViewModel`, and navigation contracts must be created as shared abstractions (allowed by spec §4.1).
  - Known environment issue: `:app:detekt` fails because the Gradle daemon runs Java 25 (`gradle/gradle-daemon-jvm.properties`, `toolchainVersion=25`) while detekt 1.23.8 does not support it. This must be resolved during implementation (see Risks).

## 2. Task Breakdown

| Task | Description | Layer / Scope | Implements | Depends on | Completion criterion |
|------|-------------|----------------|------------|------------|----------------------|
| T-01 | Create shared base abstractions in `:core:common`: `Resource<T>` (Success / Error / Loading), `BaseViewModel<State, Event, Effect>` (StateFlow + event/effect orchestration), and `safeApiCall` network wrapper. Pure Kotlin where possible; no feature-specific logic. | `:core:common` | REQ-01, REQ-05, REQ-20, REQ-28 (enablers) | — | Types compile in `:core:common`; unit tests for `BaseViewModel` state/event/effect contract pass. |
| T-02 | Create `:features:series` module: `build.gradle.kts` (bundles common/compose/koin/test, Retrofit + OkHttp, Room + KSP, Coil; deps on `:core:common` and `:core:resources`), `AndroidManifest.xml`, and register it in `settings.gradle.kts`. | `gradle` / module setup | REQ-01 (enabler) | T-01 | Module resolves in Gradle sync; `./gradlew :features:series:tasks` succeeds. |
| T-03 | Domain models: `Series` data class and `SeriesError` sealed type (domain error codes, no Android imports). | `domain` | REQ-09, REQ-20, REQ-28 | T-02 | Types compile in `domain` package with zero Android/framework imports. |
| T-04 | Repository interface `SeriesRepository` (`getCatalog`, `searchSeries`, `observeFavorites`, `toggleFavorite`) and use cases: `GetCatalogUseCase`, `GetTopPopularUseCase`, `SearchSeriesUseCase`, `ToggleFavoriteUseCase`, `ObserveFavoritesUseCase`. | `domain` | REQ-01, REQ-02, REQ-07, REQ-10, REQ-12, REQ-15 | T-03 | Interfaces + use cases compile; `GetTopPopularUseCase` is a pure function. |
| T-05 | DTOs (`ShowDto`, `SearchShowDto`, `RatingDto`, `ImageDto`) with kotlinx-serialization, plus mappers `ShowDto.toDomain()` (HTML-strip `summary`, parse `premiered` year, map `image.medium`). | `data` | REQ-01, REQ-04 | T-03 | Mapper unit-testable; compiles against TVmaze JSON shape. |
| T-06 | Remote data source: Retrofit `SeriesApiService` (`GET search/shows?q=`, `GET shows?page=`), OkHttp client with logging interceptor, base URL `https://api.tvmaze.com/`. | `data` | REQ-01, REQ-11 | T-02, T-05 | Service interface compiles; Retrofit instance buildable in DI. |
| T-07 | Local data source (Room): `SeriesDatabase`, `SeriesDao`, `favorite_series` entity; `observeFavoriteIds(): Flow<Set<Long>>`, `addFavorite`, `removeFavorite`. | `data` | REQ-07, REQ-08, REQ-10 | T-02 | Room compiles via KSP; DAO methods match spec contract. |
| T-08 | `SearchResultCache` (in-memory, per-query, `CACHE_TTL_MS = 5 * 60 * 1000`, injectable `now`/Clock) with `get(query, now)` / `put(query, results, now)`. | `data` | REQ-15, REQ-16, REQ-17 | T-03 | Cache compiles; TTL expiry logic is deterministic and unit-testable. |
| T-09 | `SeriesRepositoryImpl` implementing `SeriesRepository`: catalog + search via remote (cache-aware: valid cache → no network; expired → network + cache update), favorites via Room, `safeApiCall`/`Resource` error mapping. | `data` | REQ-01, REQ-05, REQ-08, REQ-09, REQ-15, REQ-16, REQ-17, REQ-20 | T-04, T-06, T-07, T-08 | Repository compiles; all spec behaviors implemented and mock-testable. |
| T-10 | Unit tests: `GetTopPopularUseCaseTest`, `SearchResultCacheTest`, `SearchSeriesUseCaseTest`. | `tests` | REQ-02, REQ-12, REQ-15, REQ-16, REQ-17 | T-04, T-08 | All tests green. |
| T-11 | Unit tests: `SeriesRepositoryImplTest` (cache hit → no remote call; expired → remote + update; miss → remote + store; failure → error + cache unchanged; toggleFavorite add/remove). | `tests` | REQ-08, REQ-15, REQ-16, REQ-17, REQ-20 | T-09 | All tests green. |
| T-12 | `SeriesViewModel : BaseViewModel<SeriesUiState, SeriesUiEvent, SeriesUiEffect>`: initial load, debounced (400 ms) search with Job cancellation of in-flight searches, filter state (genre + favoritesOnly), optimistic favorite toggle with revert on failure, refresh handling, error-code mapping. | `presentation` | REQ-01, REQ-05, REQ-06, REQ-08, REQ-09, REQ-10, REQ-12, REQ-13, REQ-14, REQ-18, REQ-21, REQ-22, REQ-23, REQ-24, REQ-25, REQ-26, REQ-27, REQ-28 | T-04, T-09 | ViewModel compiles; state transitions match spec events. |
| T-13 | Unit tests: `SeriesViewModelTest` (Turbine) — initial load, search cancellation without stale results, debounced latest-query-only results, optimistic favorite, favoritesOnly filter, genre filter, refresh failure → snackbar effect. | `tests` | REQ-10, REQ-13, REQ-14, REQ-22, REQ-23, REQ-26, REQ-28 | T-12 | All tests green. |
| T-14 | Strings: `features/series/src/main/res/values/strings.xml` (English) + `values-es/strings.xml` (Spanish) per spec §4.3, including `series_screen_title` and `series_action_toggle_theme`. | `res` | REQ-19, REQ-25, REQ-29, REQ-30 (UI text) | T-02 | Resources compile; no hardcoded user-facing strings in code. |
| T-15 | Composables: `SeriesScreen` (Scaffold with zeroed `contentWindowInsets` + `PullToRefreshBox`), `SeriesSearchBar`, `TopPopularCarousel` / `TopPopularCard`, `SeriesFilterChips` (max 7 genre chips via `MAX_GENRE_CHIPS`), `SeriesVerticalList` / `SeriesListItem`, `SeriesLoadingState` (shimmer), `SeriesErrorState`, `SeriesEmptyState` — Material 3, dynamic color, Coil posters, `animateItem`, no hardcoded colors. Layout per spec §3.3: fixed `Column` with [title row ("Series" + theme toggle `IconButton`), `SeriesSearchBar`, `SeriesFilterChips`] followed by a `LazyColumn` with the scrollable content; no `stickyHeader` logic. | `presentation` | REQ-01, REQ-02, REQ-03, REQ-04, REQ-06, REQ-07, REQ-11, REQ-18, REQ-19, REQ-21, REQ-25, REQ-26, REQ-27, REQ-29, REQ-31, REQ-32, REQ-33 | T-12, T-14 | Screen renders all states; compiles with zero warnings. |
| T-16 | Koin DI: `features/series/di/SeriesModule.kt` (api, db/dao, cache, repository, use cases, viewModel). | `di` | REQ-01 (wiring) | T-06, T-07, T-08, T-09, T-12 | Koin module compiles; all bindings resolvable. |
| T-17 | Navigation & theming: add `@Serializable object SeriesRoute` in `:core:common/navigation/`, register the Series destination in `:app` `AppNavHost` as start destination, and delete the temporary `HomePlaceholderScreen` + `Screen.Home` + `home_placeholder_message` string (no traces left). In `MainActivity`: own the theme state (`isDarkTheme`, initialized from `isSystemInDarkTheme()`), apply `ChallengeIberiaTheme(darkTheme = ...)`, call `enableEdgeToEdge` with a `SystemBarStyle` reacting to the app theme (REQ-30), and propagate `isDarkTheme` / `onToggleTheme` through `AppNavHost` to `SeriesScreen`. | `di` / `:app` | REQ-01 (wiring), REQ-29, REQ-30 | T-15, T-16 | App builds; Series screen is the start destination; theme toggle switches light/dark and status bar icons stay legible on both themes; placeholder fully removed. |
| T-18 | Final verification: `./gradlew spotlessApply detekt testDebugUnitTest` (full chain) + accessibility audit per `.agent/skills/accessibility-audit/SKILL.md` + manual smoke test (double search cancellation, airplane-mode error, favorite persistence, pull-to-refresh, theme toggle with status bar legibility, anchored search bar + chips while scrolling) + update `.agent/memory/STATE.md`. | `verification` | All REQs | T-10, T-11, T-13, T-15, T-16, T-17 | Build successful, all tests passing, detekt clean, audit documented, STATE.md updated. |

**Traceability check**: REQ-01 … REQ-33 from the approved spec are all covered by at least one task above (REQ-01→T-01/T-04/T-06/T-09/T-12/T-15/T-16/T-17; REQ-02→T-04/T-10/T-15; REQ-03→T-15; REQ-04→T-05/T-15; REQ-05→T-01/T-09/T-12; REQ-06→T-12/T-15; REQ-07→T-04/T-07/T-15; REQ-08→T-07/T-09/T-11/T-12; REQ-09→T-03/T-09/T-12; REQ-10→T-04/T-07/T-12/T-13; REQ-11→T-06/T-15; REQ-12→T-04/T-10/T-12; REQ-13/14→T-12/T-13; REQ-15/16/17→T-08/T-09/T-10/T-11; REQ-18→T-12/T-15; REQ-19→T-15; REQ-20→T-01/T-09/T-11; REQ-21→T-12/T-15; REQ-22→T-12/T-13; REQ-23→T-12/T-13; REQ-24→T-12; REQ-25→T-12/T-14/T-15; REQ-26→T-12/T-13/T-15; REQ-27→T-12/T-15; REQ-28→T-01/T-03/T-09/T-12/T-13; REQ-29→T-14/T-15/T-17; REQ-30→T-14/T-17/T-18; REQ-31→T-15; REQ-32→T-15; REQ-33→T-15). No gaps.

## 3. Verification Plan

- [ ] `./gradlew spotlessApply detekt testDebugUnitTest` — must pass (requires resolving the detekt/JDK issue first, see Risks)
- [ ] Accessibility audit (UI involved): audit against `.agent/skills/accessibility-audit/SKILL.md`
- [ ] Manual smoke test: double-search cancellation, airplane-mode search error, favorite persistence across process death, pull-to-refresh, theme toggle (status bar icons legible on both themes), anchored search bar + chips while scrolling
- [ ] Update `.agent/memory/STATE.md` after completion

## 4. Risks & Open Questions

- **detekt vs Java 25 (RESOLVED 2026-12-06)**: The daemon JVM was pinned to Java 25, which detekt 1.23.8 cannot parse. Fixed by regenerating `gradle/gradle-daemon-jvm.properties` with `./gradlew updateDaemonJvm --jvm-version=17`. Full chain `./gradlew spotlessApply detekt testDebugUnitTest assembleDebug` verified — BUILD SUCCESSFUL. No longer blocks T-18.
- **`Resource<T>` / `BaseViewModel` must be created**: Confirmed — `:core:common` has no production sources. T-01 creates them as shared abstractions before any feature code. This is the first task and blocks everything else.
- **Top 7 derivation**: TVmaze offers no popularity endpoint; the spec documents deriving the Top 7 from `rating.average` descending. Accepted product decision — no open question.
- **TVmaze rate limit**: ~20 requests / 10 s per IP. The 400 ms debounce plus the 5-minute cache keep us well within limits; no mitigation needed beyond the spec.
- **Room + KSP setup**: The module must wire the KSP plugin correctly with AGP 9.x / Kotlin 2.4.x; if version friction appears, fall back to the versions already proven in `gradle/libs.versions.toml`.

---

> **HUMAN GATE — STOP**: The implementation plan is drafted and requires user review and approval. Implementation MUST NOT start until the user explicitly approves this plan in writing.
