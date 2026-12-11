<p align="center">
  <img src="challenge_icon.svg" width="96" alt="ChallengeIberia Launcher Icon" />
</p>

# ChallengeIberia 🚀

> **Languages**: [English](README.md) | [Español](README_ES.md)

> This project was built using [HarnessAndroid](https://github.com/makoionut/HarnessAndroid) as the starting template — a public repository of my own authorship, designed for bootstrapping professional Android applications prepared for seamless autonomous AI agent collaboration following Spec-Driven Development (SDD).

---


## 📡 Remote Data Source: TVmaze API

The Series feature is powered by the [TVmaze API](https://www.tvmaze.com/api) — a free, open REST API for TV show information. No API key or authentication is required.

- **Base URL**: `https://api.tvmaze.com`
- **No auth, no rate-limit token**: TVmaze allows anonymous access with a fair-use limit (~20 requests / 10s per IP), which is sufficient for this app's read-only usage.
- **Data provided**: show names, posters, genres, premiere dates, ratings, summaries (HTML, sanitized in the mappers), schedules and cast members.

- **Endpoints used**:
  - `GET /shows?page={n}` — paginated catalog of shows (used for the catalog and the top popular carousel).
  - `GET /search/shows?q={query}` — show search by name.
  - `GET /shows/{id}` — full show details (schedule, genres, rating, summary, image).
  - `GET /shows/{id}/cast` — show cast members.

---

## 🏛️ Architecture & System Blueprint

### 1. High-Level System Architecture
```mermaid
graph TD
    subgraph App Module [:app]
        A[ChallengeIberiaApplication] --> B[MainActivity]
        B --> C[AppNavHost]
    end

    subgraph Core Modules
        D[:core:common] --> E[:core:resources]
    end

    subgraph Feature Modules
    end

    A --> D
    A --> E
```

### 2. Clean Architecture & MVVM + UDF Layer Flow
```mermaid
graph LR
    subgraph Presentation Layer
        UI[Jetpack Compose UI] -->|User Events| VM[BaseViewModel]
        VM -->|UiState Flow| UI
    end

    subgraph Domain Layer
        VM -->|Invoke| UC[UseCases]
        UC -->|Repository Interface| REPO_IF[Repository Contract]
    end

    subgraph Data Layer
        REPO_IF -.->|Impl| REPO_IMPL[Repository Impl]
        REPO_IMPL -->|Fetch| NET[Retrofit / Remote DataSource]
        REPO_IMPL -->|Cache| DB[Room / DataStore]
    end
```

### 3. Concurrency, Debounce & Job Cancellation
- **Structured Concurrency**: All asynchronous operations and network requests are managed strictly via `viewModelScope` and structured coroutines (`Dispatchers.IO`), with `GlobalScope` strictly prohibited.
- **Search Debounce & Job Cancellation**: As-you-type search queries are throttled with a **400 ms debounce** (`delay(400.milliseconds)`). Every new keystroke cancels the in-flight search `Job` (`searchJob?.cancel()`), preventing network congestion and race conditions where slower obsolete responses could overwrite newer ones. An atomic sequence token (`searchSequence`) provides an extra layer of safety.

### 4. Cache & Performance Strategy
- **In-Memory `SearchResultCache`**: Catalog data and search results are cached in memory using a high-performance `HashMap` with a **5-minute TTL** (`CACHE_TTL_MS = 30000L`).
- **Injectable Clock (`now`)**: To ensure 100% deterministic unit testing without relying on `Thread.sleep` or static system time, `SearchResultCache` accepts an injectable clock function (`now: () -> Long = System::currentTimeMillis`).
- **Cache-First Repository Flow (`SeriesRepositoryImpl`)**: Requests check the cache first (**Cache Hit** returns data instantly without network overhead; **Cache Miss / Expired** fetches fresh data via `safeApiCall`, updates the cache, and returns the result).

### 5. Local Persistence (Room Database & Favorites)
- **Room Database (`SeriesDatabase` & `SeriesDao`)**: Local SQLite persistence for managing user favorite series (`favorite_series` table).
- **Reactive Favorites Observation**: `observeFavorites()` exposes a reactive `Flow<Set<Long>>` via Room, allowing real-time UI updates across the catalog and popular list whenever favorites are toggled.
- **Optimistic UI Updates with Revert**: Toggling a favorite updates the UI state optimistically immediately; if the database operation fails (`LocalErrorCodes.LOCAL_PERSISTENCE_FAILED`), the favorite state is reverted and a Snackbar error effect is emitted.

### 6. Quality Harness & Verification Pipeline
```mermaid
graph TD
    START([Developer / AI Agent Change]) --> SPOTLESS[Spotless Format: ./gradlew spotlessApply]
    SPOTLESS --> DETEKT[Static Analysis: ./gradlew detekt]
    DETEKT --> TESTS[Unit Tests & Turbine: ./gradlew testDebugUnitTest]
    TESTS --> VERIFIED{All Checks Pass?}
    VERIFIED -->|Yes| BUILD[Build Debug: ./gradlew assembleDebug]
    VERIFIED -->|No| FIX[Fix Lints / Tests]
    FIX --> START
```
---


## 🤖 AI Agent Workflow (3 Operating Modes - SDD)

Autonomous AI agent collaboration is built upon **Spec-Driven Development (SDD)**. It is structured in three strictly separated operating modes, each with its own protocol under `.agent/rules/`, integration of the accessibility skill (`accessibility-audit`), and a mandatory **Human Gate** before moving forward:

```mermaid
graph TD
    subgraph Mode 1: Design Phase
        SW[Mode 1: SPEC_WRITER<br/>EARS Spec Creation] -->|Human Gate:<br/>Spec Approval| PL
    end

    subgraph Mode 2: Planning Phase
        PL[Mode 2: PLANNER<br/>Task Breakdown & REQ Traceability] -->|Human Gate:<br/>Plan Approval| IM
    end

    subgraph Mode 3: Execution & Quality Phase
        IM[Mode 3: IMPLEMENTER<br/>Clean Architecture & MVVM] --> A11Y[Accessibility Audit Skill<br/>accessibility-audit<br/>48dp Target, TalkBack, Semantics]
        A11Y --> VER[Verification Harness<br/>Spotless, Detekt, Unit Tests]
        VER -->|Pass| DONE([Feature Complete])
        VER -->|Fail| FIX[Fix Lints / Tests / A11y]
        FIX --> IM
    end
```

| Mode | Protocol | Input | Output | Restriction |
| :--- | :--- | :--- | :--- | :--- |
| **1. SPEC_WRITER** | `SPEC_WRITER.md` | Feature request | `.agent/outputs/spec/<feature_name>.md` (EARS notation) | No source code — only `.agent/outputs/spec/` |
| **2. PLANNER** | `PLANNER.md` | Approved spec | `.agent/outputs/plans/<feature_name>.md` (task breakdown with REQ traceability) | No source code — only `.agent/outputs/plans/` |
| **3. IMPLEMENTER** | `IMPLEMENTER.md` | Approved spec **and** plan | Implementation + unit tests across Clean Architecture layers | Must pass the verification harness |

- **Spec traceability**: every plan task references the requirements (REQ-xx) it implements; a requirement with no task stops the process.
- **Human Gates**: neither implementation nor planning proceeds without explicit written approval from the user in the current conversation.

---

## ♿ Accessibility & UI Compliance (`accessibility-audit` Skill)

Inclusive design is a first-class citizen in ChallengeIberia. Every UI component developed across feature modules must adhere to accessibility standards enforced via our built-in agent skill (`.agent/skills/accessibility-audit/SKILL.md`):
- **48dp Touch Target Rule**: All interactive elements (buttons, icons with actions, chips) must guarantee a minimum touch target of `48.dp x 48.dp`.
- **Content Descriptions**: Informative images and icon buttons must use explicit string resources (`stringResource(R.string.xxx)`), while purely decorative assets must set `contentDescription = null`.
- **TalkBack Semantics**: Complex cards and list items must group descendants using `Modifier.semantics(mergeDescendants = true)` for screen reader clarity.
- **Scalable Typography**: Use `sp` units for all text to respect system font scaling preferences.

---

## 💡 How it Works

ChallengeIberia is a modern TV series exploration application powered by the public TVmaze API. Its core operational flow and features include:

1. **Catalog & Top Popular Carousel**: Upon opening the app, shows are loaded paginated and the top 7 most popular titles are displayed in an interactive top carousel alongside the main catalog.
2. **Real-Time Search with Debounce**: As-you-type search queries are throttled with a **400 ms debounce** to prevent redundant network requests while typing.
3. **Series Details Screen**: Selecting any show navigates to a detail view displaying comprehensive metadata (HTML-sanitized synopsis, status, localized genres, premiere date, rating, schedule, network, and cast members).
4. **Favorites System (Room)**: Allows toggling series as favorites with optimistic UI updates and local reactive persistence via Room SQLite database.

> [!NOTE]
> 🔍 **Monitoring Cache & Cancellation via Logcat**:
> To verify in real time the behavior of **in-memory caching** (Cache Hit vs Cache Miss / TTL Expiration) and **in-flight task cancellation** while typing quickly in search, open Logcat in Android Studio and filter by tag:
> ```text
> tag:ApiLogger
> ```
> You will observe detailed diagnostics such as:
> - `CACHE HIT <- getCatalog (...)` / `CACHE HIT <- searchSeries ...`
> - `CACHE MISS -> getCatalog` / `CACHE MISS -> searchSeries ...`
> - `SEARCH CANCELLED (debounced by new keystroke), job=...`

---

## 📱 How it Looks

<p align="center">
  <img src="screen_recording.gif" width="300" alt="ChallengeIberia App Preview" />
</p>

---

## 🧰 Technology Stack & Bundles

Centralized in `gradle/libs.versions.toml`:
- **Runtime**: Kotlin 2.x, Coroutines & Flow
- **UI**: Jetpack Compose (BOM), Material 3, Material Icons Extended
- **DI**: Koin (`io.insert-koin:koin-androidx-compose`)
- **Networking**: Retrofit 3.x, OkHttp Logging Interceptor
- **Persistence**: Room 2.x, Preferences DataStore 1.3
- **Testing**: JUnit 4, MockK, Coroutines Test, Turbine

---

## 🛡️ Verification Protocol

Never commit without passing the verifications:
```bash
./gradlew spotlessApply detekt testDebugUnitTest
```
