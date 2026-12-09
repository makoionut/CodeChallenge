# Implementation Plan: Series Details

## 1. Inputs

- **Approved Spec**: `.agent/outputs/spec/series_details.md`
- **Spec Approval**: 2026-12-06 — the user approved the spec in writing during this conversation ("spec aprobada"), then requested omitting director/crew information ("ya que la api no retorna la información del director, omitelo"); the spec was updated accordingly (director/crew removed, REQ renumbered to REQ-D01…REQ-D13).
- **Module**: `:features:series` (new `details` package set; no new Gradle module)
- **Current Project State (2026-12-06)**:
  - Series Library v1 is fully implemented and verified (23 unit tests green, detekt/spotless clean, APK assembles).
  - `:core:common` already provides `Resource<T>`, `BaseViewModel`, `safeApiCall`, and `SeriesRoute`.
  - `SeriesApiService` (Retrofit) exists with `searchShows` and `getShows`; `ImageDto` is reusable for cast images.
  - `onNavigateToSeriesDetails: (Long) -> Unit` is already reserved in `SeriesScreen`'s contract but not wired; this plan wires it.
  - No new Gradle dependencies required (Retrofit, Coil, Koin, compose bundles already present).

## 2. Task Breakdown

| Task | Description | Layer / Scope | Implements | Depends on | Completion criterion |
|------|-------------|----------------|------------|------------|----------------------|
| T-01 | Create `@Serializable data class SeriesDetailsRoute(val seriesId: Long)` in `:core:common/navigation/` (next to `SeriesRoute`). | `:core:common` / navigation | REQ-D02 | — | Route compiles; serializable for NavHost type-safe navigation. |
| T-02 | Domain models: `SeriesDetails`, `CastMember` (pure Kotlin, no Android imports). | `domain` | REQ-D06, REQ-D11 | — | Types compile in `domain` package with zero Android imports. |
| T-03 | `SeriesRepository` extended with `getSeriesDetails` / `getCast` (single repository for the feature) and use cases `GetSeriesDetailsUseCase`, `GetSeriesCastUseCase`. | `domain` | REQ-D05, REQ-D10, REQ-D11 | T-02 | Interfaces + use cases compile; id validation in `GetSeriesDetailsUseCase`. |
| T-04 | DTOs: `ShowDetailsDto` (superset of `ShowDto`: adds `type`, `language`, `status`, `ended`, `officialSite`, `schedule`, `averageRuntime`, `network`, `webChannel`), `CastEntryDto`/`PersonDto`/`CharacterDto`, plus mappers `toDomain()` (HTML strip, network→webChannel fallback, schedule summary, hero fallback to medium). | `data` | REQ-D06, REQ-D11 | T-02 | Mappers compile against TVmaze JSON shape; unit-testable. |
| T-05 | Extend Retrofit `SeriesApiService`: `getShow(@Path id)`, `getShowCast(@Path id)`. | `data` | REQ-D05, REQ-D10 | T-04 | Service compiles; endpoints match spec §3.2. |
| T-06 | `SeriesRepositoryImpl` extended with `getSeriesDetails` / `getCast` via `safeApiCall` + `Resource` error mapping (no separate details repository). | `data` | REQ-D05, REQ-D08, REQ-D10, REQ-D13 | T-03, T-05 | Repository compiles; all spec behaviors mock-testable. |
| T-07 | Unit tests: `GetSeriesDetailsUseCaseTest` + details cases merged into `SeriesRepositoryImplTest` (field mapping incl. fallbacks, error propagation). | `tests` | REQ-D06, REQ-D08, REQ-D11 | T-06 | All tests green. |
| T-08 | `SeriesDetailsViewModel : BaseViewModel<SeriesDetailsUiState, SeriesDetailsUiEvent, SeriesDetailsUiEffect>`: load show + cast in parallel, cast failure → hide section without full-screen error, retry. Receives `seriesId` via Koin parameter injection. | `presentation` | REQ-D05, REQ-D07, REQ-D08, REQ-D09, REQ-D10, REQ-D12, REQ-D13 | T-06 | ViewModel compiles; state transitions match spec events. |
| T-09 | Unit tests: `SeriesDetailsViewModelTest` (Turbine) — initial load, cast failure non-blocking, show failure → retry. | `tests` | REQ-D07, REQ-D08, REQ-D09, REQ-D12, REQ-D13 | T-08 | All tests green. |
| T-10 | Strings: `series_details_*` per spec §4 (English + `values-es`). | `res` | REQ-D03, REQ-D06 (UI text) | — | Resources compile; no hardcoded user-facing strings. |
| T-11 | Composables: `SeriesDetailsScreen` (Scaffold + top bar with title + back icon), `SeriesDetailsContent`, `SeriesDetailsHero`, `SeriesDetailsInfoSection`, `SeriesCastRow`/`SeriesCastItem` (circular photo + name below), `SeriesDetailsLoadingState`, `SeriesDetailsErrorState` — M3, Coil, no hardcoded colors. | `presentation` | REQ-D03, REQ-D04, REQ-D06, REQ-D07, REQ-D08, REQ-D11 | T-08, T-10 | Screen renders all states; compiles with zero warnings. |
| T-12 | Koin DI: extend `seriesModule` with repository, use cases, and `viewModel { SeriesDetailsViewModel(...) }` with parameter injection. | `di` | REQ-D05 (wiring) | T-06, T-08 | Koin resolves all bindings; parameter injection works. |
| T-13 | Navigation wiring: register `SeriesDetailsRoute` destination in `:app` `AppNavHost` (with `onBackClick = navController::popBackStack`), and wire `onNavigateToSeriesDetails` in `SeriesScreen` to navigate with the tapped show's id (list rows and carousel cards). | `di` / `:app` | REQ-D01, REQ-D04 | T-11, T-12 | App builds; tapping any library item navigates to details; back returns preserving library state. |
| T-14 | Final verification: `./gradlew spotlessApply detekt testDebugUnitTest` (full chain) + accessibility audit per `.agent/skills/accessibility-audit/SKILL.md` + manual smoke test (navigate from list and carousel, back preserves state, airplane-mode error + retry, cast without images shows placeholder) + update `.agent/memory/STATE.md`. | `verification` | All REQ-D | T-07, T-09, T-11, T-12, T-13 | Build successful, all tests passing, detekt clean, audit documented, STATE.md updated. |

**Traceability check**: REQ-D01→T-13; REQ-D02→T-01; REQ-D03→T-10/T-11; REQ-D04→T-11/T-13; REQ-D05→T-03/T-05/T-06/T-08/T-12; REQ-D06→T-02/T-04/T-10/T-11; REQ-D07→T-08/T-09/T-11; REQ-D08→T-06/T-08/T-09/T-11; REQ-D09→T-08/T-09; REQ-D10→T-03/T-05/T-06/T-08; REQ-D11→T-02/T-03/T-04/T-07/T-11; REQ-D12→T-08/T-09; REQ-D13→T-06/T-08/T-09. No gaps.

## 3. Verification Plan

- [ ] `./gradlew spotlessApply detekt testDebugUnitTest` — must pass
- [ ] Accessibility audit (UI involved): audit against `.agent/skills/accessibility-audit/SKILL.md`
- [ ] Manual smoke test: navigate from list row and carousel card, back preserves library state, airplane-mode error + retry, cast member without image shows placeholder
- [ ] Update `.agent/memory/STATE.md` after completion

## 4. Risks & Open Questions

- **Cast partial failure**: The spec requires non-blocking behavior when the cast request fails but the show loads. The ViewModel must launch show and cast as separate coroutines so one failure doesn't cancel the other.
- **Koin parameter injection**: `SeriesDetailsViewModel` needs `seriesId` at navigation time. Koin supports this via `viewModel { (seriesId: Long) -> SeriesDetailsViewModel(get(), seriesId) }` and `koinViewModel<SeriesDetailsViewModel> { parametersOf(seriesId) }` in Compose — verify the exact API against the Koin version in `libs.versions.toml` during T-12.
- **`ShowDetailsDto` field drift**: TVmaze's full show payload is large; only declare fields the screen uses (plus `schedule`/`network`/`webChannel` nesting) to keep parsing resilient — unknown fields are ignored by kotlinx-serialization by default.

---

> **HUMAN GATE — STOP**: The implementation plan is drafted and requires user review and approval. Implementation MUST NOT start until the user explicitly approves this plan in writing.
