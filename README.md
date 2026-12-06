<p align="center">
  <img src="harness_icon.svg" width="96" alt="ChallengeIberia Launcher Icon" />
</p>

# ChallengeIberia 🚀

> *"Oval glasses. Impeccable modular boundaries. Clean Architecture that runs on the first build."*

Welcome to **ChallengeIberia** — a production-grade, multi-module Android template crafted for strict architectural compliance, bulletproof testability, and autonomous AI agent workflows. This repository is your battle-tested starting point for building uncompromising Android applications from scratch.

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

### 2. Multi-Module Topology & Dependency Matrix

| Module | Depends On | Description |
| :--- | :--- | :--- |
| **`:app`** | All Core & Feature modules | Entry point, Koin initialization, Central NavHost |
| **`:core:common`** | `:core:resources` | Base abstractions (`BaseViewModel`, `Resource<T>`, `UiText`, safe API calls) |
| **`:core:resources`** | None | Design system (Material 3 Themes, Colors, Typography, Strings) |
| **`:features:*`** | `:core:common`, `:core:resources` | Scalable feature modules (Domain, Data, Presentation). **No horizontal dependencies between features.** |

### 3. Clean Architecture & MVVM + UDF Layer Flow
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

### 4. Quality Harness & Verification Pipeline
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

## 📐 Core Principles & Design Philosophy

- **Clean Architecture + MVVM + UDF**: Unidirectional Data Flow keeps UI predictable and state mutations ironclad.
- **Strict Modularity**: Zero horizontal coupling between features. Every feature is an isolated vertical slice.
- **Agent-Ready**: Pre-configured with `.agent/` instructions, EARS specs, and specialized skills for autonomous AI agent collaboration.

---

## 🤖 AI Agent Workflow (3 Operating Modes)

Autonomous work is structured in three strictly separated modes, each with its own protocol under `.agent/rules/` and a mandatory **Human Gate** before moving forward:

```mermaid
graph LR
    SW[Mode 1: SPEC_WRITER<br/>Design Only] -->|Human Gate:<br/>spec approval| PL[Mode 2: PLANNER<br/>Implementation Planning]
    PL -->|Human Gate:<br/>plan approval| IM[Mode 3: IMPLEMENTER<br/>Coding & Testing]
    IM -->|Verification harness| DONE([Feature Complete])
```

| Mode | Protocol | Input | Output | Restriction |
| :--- | :--- | :--- | :--- | :--- |
| **1. SPEC_WRITER** | `SPEC_WRITER.md` | Feature request | `.agent/outputs/spec/<feature_name>.md` (EARS notation) | No source code — only `.agent/outputs/spec/` |
| **2. PLANNER** | `PLANNER.md` | Approved spec | `.agent/outputs/plans/<feature_name>.md` (task breakdown with REQ traceability) | No source code — only `.agent/outputs/plans/` |
| **3. IMPLEMENTER** | `IMPLEMENTER.md` | Approved spec **and** plan | Implementation + unit tests across Clean Architecture layers | Must pass the verification harness |

- **Spec traceability**: every plan task references the requirements (REQ-xx) it implements; a requirement with no task stops the process.
- **Human Gates**: neither implementation nor planning proceeds without explicit written approval from the user in the current conversation.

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

## ♿ Accessibility & UI Compliance (`accessibility-audit` Skill)

Inclusive design is a first-class citizen in ChallengeIberia. Every UI component developed across feature modules must adhere to accessibility standards enforced via our built-in agent skill (`.agent/skills/accessibility-audit/SKILL.md`):
- **48dp Touch Target Rule**: All interactive elements (buttons, icons with actions, chips) must guarantee a minimum touch target of `48.dp x 48.dp`.
- **Content Descriptions**: Informative images and icon buttons must use explicit string resources (`stringResource(R.string.xxx)`), while purely decorative assets must set `contentDescription = null`.
- **TalkBack Semantics**: Complex cards and list items must group descendants using `Modifier.semantics(mergeDescendants = true)` for screen reader clarity.
- **Scalable Typography**: Use `sp` units for all text to respect system font scaling preferences.

---

## 🛡️ Verification Protocol

Never merge without passing the golden triad:
```bash
./gradlew spotlessApply detekt testDebugUnitTest
```

---

## ✏️ Renaming the Project

This is a template — make it yours. Run the interactive rename script from the project root to fully rebrand it (project name, base package, `applicationId`, namespaces, source directories and the `Application` class):

```bash
./rename-project.sh
```

It will prompt for the new project name and base package, show a summary, and ask for confirmation. Non-interactive usage is also supported:

```bash
./rename-project.sh --name "MyApp" --package com.example.myapp
./rename-project.sh --dry-run   # preview the changes without applying them
```

> ⚠️ The script requires a clean git working tree (it uses `git mv` to preserve file history). After renaming, run `./gradlew clean assembleDebug` and the verification harness.

---

## 🛠️ Guide: Spun-up a New Feature Module

> 💡 **Tip**: You can follow the manual example below step-by-step, or simply ask your AI coding agent to generate and wire the new feature module for you automatically!

1. **Create Module Directory**: `features/<feature_name>/`
2. **Configure `build.gradle.kts`**:
   ```kotlin
   plugins {
       id("com.android.library")
       alias(libs.plugins.kotlin.compose)
       alias(libs.plugins.kotlin.serialization)
       alias(libs.plugins.spotless)
       alias(libs.plugins.detekt)
   }

   android {
       namespace = "com.challengeiberia.features.<feature_name>"
   }

   dependencies {
       implementation(project(":core:common"))
       implementation(project(":core:resources"))
       implementation(platform(libs.androidx.compose.bom))
       implementation(libs.bundles.common)
       implementation(libs.bundles.compose)
       implementation(libs.bundles.koin)
       debugImplementation(libs.androidx.compose.ui.tooling)

       testImplementation(libs.bundles.test)
       androidTestImplementation(libs.bundles.androidTest)
   }
   ```
3. **Register in `settings.gradle.kts`**: `include(":features:<feature_name>")`
4. **Implement Clean Layers**: Domain, Data, Presentation.
5. **Verify**: Run `./gradlew spotlessApply detekt testDebugUnitTest`.
