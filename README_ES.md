<p align="center">
  <img src="challenge_icon.svg" width="96" alt="ChallengeIberia Launcher Icon" />
</p>

# ChallengeIberia 🚀

> **Idiomas**: [English](README.md) | [Español](README_ES.md)

> Este proyecto fue construido utilizando [HarnessAndroid](https://github.com/makoionut/HarnessAndroid) como plantilla inicial — un repositorio público de mi autoría, diseñado para iniciar aplicaciones Android profesionales preparadas para la integración y colaboración autónoma con agentes de IA siguiendo Desarrollo Guiado por Especificaciones (Spec-Driven Development / SDD).

---

## 📡 Fuente de Datos Remota: API de TVmaze

La característica de Series funciona con la [API de TVmaze](https://www.tvmaze.com/api), una API REST abierta y gratuita para información de series de televisión. No se requiere clave de API ni autenticación.

- **URL Base**: `https://api.tvmaze.com`
- **Sin autenticación ni token de límite de tasa**: TVmaze permite acceso anónimo con un límite de uso justo (~20 peticiones / 10s por IP), lo cual es suficiente para el uso de solo lectura de esta app.
- **Datos proporcionados**: nombres de series, pósters, géneros, fechas de estreno, valoraciones, resúmenes (HTML, saneados en los mappers), horarios y miembros del reparto.

- **Endpoints utilizados**:
  - `GET /shows?page={n}` — catálogo paginado de series (usado para el catálogo y el carrusel superior de populares).
  - `GET /search/shows?q={query}` — búsqueda de series por nombre.
  - `GET /shows/{id}` — detalles completos de una serie (horarios, géneros, valoración, resumen, imagen).
  - `GET /shows/{id}/cast` — miembros del reparto de la serie.

---

## 🏛️ Arquitectura y Blueprint del Sistema

### 1. Arquitectura de Alto Nivel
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

### 2. Clean Architecture y Flujo de Capas MVVM + UDF
```mermaid
graph LR
    subgraph Presentation Layer
        UI[Jetpack Compose UI] -->|Eventos de Usuario| VM[BaseViewModel]
        VM -->|Flujo UiState| UI
    end

    subgraph Domain Layer
        VM -->|Inicia| UC[UseCases]
        UC -->|Interfaz de Repositorio| REPO_IF[Contrato Repository]
    end

    subgraph Data Layer
        REPO_IF -.->|Impl| REPO_IMPL[Repository Impl]
        REPO_IMPL -->|Fetch| NET[Retrofit / Remote DataSource]
        REPO_IMPL -->|Cache| DB[Room / DataStore]
    end
```

### 3. Concurrencia, Debounce y Cancelación de Jobs
- **Concurrencia Estructurada**: Todas las operaciones asíncronas y peticiones de red se gestionan estrictamente mediante `viewModelScope` y corrutinas estructuradas (`Dispatchers.IO`), estando estrictamente prohibido el uso de `GlobalScope`.
- **Debounce de Búsqueda y Cancelación de Jobs**: Las búsquedas en tiempo real se limitan con un **debounce de 400 ms** (`delay(400.milliseconds)`). Cada nueva pulsación de tecla cancela el `Job` de búsqueda en curso (`searchJob?.cancel()`), evitando la congestión de red y condiciones de carrera donde respuestas lentas anteriores pudieran sobrescribir resultados más recientes. Un token de secuencia atómico (`searchSequence`) aporta una capa extra de seguridad.

### 4. Estrategia de Caché y Rendimiento
- **`SearchResultCache` en Memoria**: Los datos del catálogo y de las búsquedas se almacenan en caché en memoria utilizando un `HashMap` de alto rendimiento con un **TTL de 5 minutos** (`CACHE_TTL_MS = 30000L`).
- **Reloj Inyectable (`now`)**: Para garantizar pruebas unitarias 100% deterministas sin depender de `Thread.sleep` o tiempo estático del sistema, `SearchResultCache` acepta una función de reloj inyectable (`now: () -> Long = System::currentTimeMillis`).
- **Flujo Cache-First en Repositorio (`SeriesRepositoryImpl`)**: Las peticiones consultan primero el caché (**Cache Hit** devuelve datos al instante sin sobrecarga de red; **Cache Miss / Expirado** obtiene datos frescos vía `safeApiCall`, actualiza el caché y retorna el resultado).

### 5. Persistencia Local (Base de Datos Room y Favoritos)
- **Base de Datos Room (`SeriesDatabase` y `SeriesDao`)**: Persistencia local SQLite para gestionar las series favoritas del usuario (tabla `favorite_series`).
- **Observación Reactiva de Favoritos**: `observeFavorites()` expone un `Flow<Set<Long>>` reactivo a través de Room, permitiendo actualizaciones de UI en tiempo real en todo el catálogo y lista popular al alternar favoritos.
- **Actualizaciones de UI Optimistas con Reversión**: Marcar como favorito actualiza el estado de la UI de forma optimista al instante; si la operación en base de datos falla (`LocalErrorCodes.LOCAL_PERSISTENCE_FAILED`), el estado de favorito se revierte y se emite un efecto de error en un Snackbar.

### 6. Pipeline de Calidad y Verificación
```mermaid
graph TD
    START([Cambio del Desarrollador / Agente AI]) --> SPOTLESS[Formato Spotless: ./gradlew spotlessApply]
    SPOTLESS --> DETEKT[Análisis Estático: ./gradlew detekt]
    DETEKT --> TESTS[Pruebas Unitarias y Turbine: ./gradlew testDebugUnitTest]
    TESTS --> VERIFIED{¿Pasan todas las verificaciones?}
    VERIFIED -->|Sí| BUILD[Compilar Debug: ./gradlew assembleDebug]
    VERIFIED -->|No| FIX[Corregir Lints / Tests]
    FIX --> START
```
---

## 🤖 Flujo de Trabajo del Agente de IA (3 Modos de Operación SDD)

El trabajo autónomo mediante agentes de IA está diseñado bajo el enfoque **Spec-Driven Development (SDD)**. Se estructura en tres modos estrictamente separados, cada uno con su propio protocolo bajo `.agent/rules/`, la integración del skill de accesibilidad (`accessibility-audit`) y una **Puerta Humana** obligatoria antes de avanzar:

```mermaid
graph TD
    subgraph Modo 1: Fase de Diseño
        SW[Modo 1: SPEC_WRITER<br/>Especificación EARS] -->|Puerta Humana:<br/>Aprobación de Spec| PL
    end

    subgraph Modo 2: Fase de Planificación
        PL[Modo 2: PLANNER<br/>Desglose de Tareas & Trazabilidad REQ] -->|Puerta Humana:<br/>Aprobación del Plan| IM
    end

    subgraph Modo 3: Fase de Ejecución y Calidad
        IM[Modo 3: IMPLEMENTER<br/>Clean Architecture & MVVM] --> A11Y[Skill de Accesibilidad<br/>accessibility-audit<br/>Target 48dp, TalkBack, Semántica]
        A11Y --> VER[Harness de Verificación<br/>Spotless, Detekt, Pruebas Unitarias]
        VER -->|Pasa| DONE([Feature Completada])
        VER -->|Falla| FIX[Corregir Lints / Tests / A11y]
        FIX --> IM
    end
```

| Modo | Protocolo | Entrada | Salida | Restricción |
| :--- | :--- | :--- | :--- | :--- |
| **1. SPEC_WRITER** | `SPEC_WRITER.md` | Solicitud de feature | `.agent/outputs/spec/<feature_name>.md` (notación EARS) | Sin código fuente — solo `.agent/outputs/spec/` |
| **2. PLANNER** | `PLANNER.md` | Especificación aprobada | `.agent/outputs/plans/<feature_name>.md` (desglose de tareas con trazabilidad REQ) | Sin código fuente — solo `.agent/outputs/plans/` |
| **3. IMPLEMENTER** | `IMPLEMENTER.md` | Especificación **y** plan aprobados | Implementación + pruebas unitarias en capas de Clean Architecture | Debe pasar el harness de verificación |

- **Trazabilidad de especificaciones**: cada tarea del plan referencia los requisitos (REQ-xx) que implementa; un requisito sin tarea detiene el proceso.
- **Puertas Humanas**: ni la implementación ni la planificación avanzan sin la aprobación explícita por escrito del usuario en la conversación actual.

---

## ♿ Accesibilidad y Diseño UI (Skill `accessibility-audit`)

El diseño inclusivo es ciudadano de primera clase en ChallengeIberia. Cada componente de UI cumple con los estándares de accesibilidad reforzados por nuestro skill interno (`.agent/skills/accessibility-audit/SKILL.md`):
- **Regla de área táctil de 48dp**: Todos los elementos interactivos (botones, iconos con acciones, chips) garantizan un área táctil mínima de `48.dp x 48.dp`.
- **Descripciones de Contenido**: Las imágenes informativas y botones de icono utilizan recursos de cadena explícitos (`stringResource(R.string.xxx)`), mientras que los elementos puramente decorativos establecen `contentDescription = null`.
- **Semántica TalkBack**: Las tarjetas complejas y elementos de lista agrupan descendientes usando `Modifier.semantics(mergeDescendants = true)` para claridad del lector de pantalla.
- **Tipografía Escalable**: Uso de unidades `sp` para todo el texto respetando las preferencias de escala de fuentes del sistema.

---

## 💡 Cómo Funciona

ChallengeIberia es una aplicación moderna de consulta de series de TV basada en la API pública de TVmaze. Su flujo operativo y características principales incluyen:

1. **Catálogo y Carrusel Popular**: Al abrir la app, se obtienen las series de forma paginada y se muestran los 7 títulos más populares en un carrusel superior interactivo, junto con el catálogo general.
2. **Búsqueda en Tiempo Real con Debounce**: Al escribir en la barra de búsqueda superior, se aplica un **debounce de 400 ms** para evitar peticiones excesivas mientras el usuario escribe.
3. **Pantalla de Detalle**: Al seleccionar cualquier serie, se navega hacia la pantalla de detalle que muestra información exhaustiva (sinopsis saneada de HTML, estado, géneros traducidos, fecha de estreno, valoración, horario, canal y miembros del reparto).
4. **Sistema de Favoritos (Room)**: Permite marcar series como favoritas con actualización optimista de UI y persistencia reactiva local en SQLite mediante Room.

> [!NOTE]
> 🔍 **Monitoreo de Caché y Cancelación en Logcat**:
> Para verificar en tiempo real el comportamiento del **caché** (Cache Hit vs Cache Miss / Expiración por TTL) y la **cancelación de tareas en vuelo** al escribir rápidamente en la búsqueda, abre Logcat en Android Studio y filtra por el tag:
> ```text
> tag:ApiLogger
> ```
> Podrás observar registros detallados como:
> - `CACHE HIT <- getCatalog (...)` / `CACHE HIT <- searchSeries ...`
> - `CACHE MISS -> getCatalog` / `CACHE MISS -> searchSeries ...`
> - `SEARCH CANCELLED (debounced by new keystroke), job=...`

---

## 📱 Así se ve

<p align="center">
  <img src="screen_recording.gif" width="300" alt="Vista previa de la aplicación ChallengeIberia" />
</p>

---

## 🧰 Stack Tecnológico y Bundles

Centralizado en `gradle/libs.versions.toml`:
- **Runtime**: Kotlin 2.x, Coroutines & Flow
- **UI**: Jetpack Compose (BOM), Material 3, Material Icons Extended
- **DI**: Koin (`io.insert-koin:koin-androidx-compose`)
- **Red**: Retrofit 3.x, OkHttp Logging Interceptor
- **Persistencia**: Room 2.x, Preferences DataStore 1.3
- **Testing**: JUnit 4, MockK, Coroutines Test, Turbine

---

## 🛡️ Protocolo de Verificación

Nunca hagas commit sin pasar las verificaciones:
```bash
./gradlew spotlessApply detekt testDebugUnitTest
```
