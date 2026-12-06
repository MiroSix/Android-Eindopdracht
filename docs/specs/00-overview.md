# 00 — Overview

OpTijd is an Android app for train travellers in Belgium. Users save their regular Routes, see live Journeys with delays and platforms, and the app builds a personal Log of Trip Observations. From that history, live data and the weather it predicts the Transfer Risk of each Departure and recommends the Safest Departure.

Terminology follows [GLOSSARY.md](../../GLOSSARY.md). Decisions with lasting impact are in [docs/adr](../adr).

**Guiding principle:** keep the code simple. Implement exactly the functionality in these specs; no extra abstraction, no speculative features.

## Spec index

| File | Content |
|---|---|
| [01-data-model.md](01-data-model.md) | Room entities, DAOs, DataStore settings, domain models |
| [02-remote-apis.md](02-remote-apis.md) | iRail and Open-Meteo via Retrofit + Moshi, connectivity |
| [03-risk-engine.md](03-risk-engine.md) | Domain layer: Reliability and the 4-step Transfer Risk engine |
| [04-screens-navigation.md](04-screens-navigation.md) | 8 screens, ViewModels, Navigation 3 |
| [05-auth-firebase.md](05-auth-firebase.md) | Firebase Authentication and App Check |
| [06-background-logging.md](06-background-logging.md) | WorkManager auto-logging of Trip Observations |
| [07-testing.md](07-testing.md) | Unit and instrumented tests, coverage |
| [08-visual-style.md](08-visual-style.md) | Colours, fonts, shapes, offset shadow, shared components (copied from SkyTracker) |

## Tech stack

| Concern | Choice |
|---|---|
| Language / UI | Kotlin, Jetpack Compose, Material 3 |
| Navigation | Navigation 3 (single back stack, bottom bar) |
| State | ViewModel + `StateFlow<UiState>` |
| Dependency injection | Manual: `AppContainer` in `OpTijdApplication`, `viewModelFactory { initializer { … } }` |
| Local database | Room (with coroutines / Flow), KSP |
| Settings | Jetpack DataStore (Preferences) |
| Networking | Retrofit + Moshi (codegen via KSP), OkHttp |
| Background work | WorkManager (`CoroutineWorker`) |
| Auth | Firebase Authentication (email/password) |
| Extra | Firebase App Check (Play Integrity / debug provider) |
| Tests | JUnit 4, kotlinx-coroutines-test, Turbine, hand-written fakes, MockWebServer, Kover |
| Build | Gradle Kotlin DSL, version catalog `libs.versions.toml`, single `app` module |
| SDK | minSdk 26, targetSdk 36, compileSdk 37.2 (the latest stable AndroidX libraries require compileSdk ≥ 37.1) |

Use the latest stable versions at project start; pin them in the version catalog.

## Architecture

Offline-first, following *Modern Android App Architecture*:

```
UI (Composables)  ──events──▶  ViewModel  ──▶  Use cases / calculators (domain)
       ▲                           │                     │
       └──── StateFlow<UiState> ◀──┘                     ▼
                                                   Repositories (data)
                                                  ┌──────┴───────┐
                                             Room + DataStore   Retrofit (iRail, Open-Meteo)
```

- **Room is the single source of truth** for Stations, Routes and Trip Observations. The UI observes Room via `Flow`; network results are written to Room, never shown directly — except live Journeys ([ADR 0001](../adr/0001-live-departures-not-persisted.md)).
- **Domain layer** (`domain/`) is pure Kotlin: no Android imports, no Room/Retrofit types. Calculators are pure functions (Kotlin `object`s, or a small class when they take a parameter); time is passed in via `java.time.Clock` for testability. Use cases may depend on the repository interfaces in `data/repository`, `data/auth` and `data/settings`: they expose only domain models, so no data-layer types leak into the domain.
- **Repositories** are interfaces with one `…Impl` each, so ViewModels and use cases can be tested with fakes.
- **Composables** are split into a stateful `XxxScreen(viewModel)` and a stateless `XxxContent(state, onEvent…)` (state hoisting). Reusable stateless components live in `ui/components`.
- **Errors:** repositories throw (`IOException`, `HttpException`); ViewModels catch and expose a Dutch message (string resource id) in the UiState, shown as a Snackbar.

## Package layout

Application id / root package: `be.vives.optijd`.

```
be.vives.optijd
├── OpTijdApplication.kt        // creates AppContainer, App Check, schedules worker
├── MainActivity.kt             // setContent { OpTijdApp() }
├── di/AppContainer.kt
├── data/
│   ├── local/                  // OpTijdDatabase, entities, DAOs, converters
│   ├── remote/irail/           // IRailApi, DTOs, mappers
│   ├── remote/openmeteo/       // OpenMeteoApi, DTOs, mappers
│   ├── network/                // ConnectivityObserver
│   ├── settings/               // SettingsRepository (DataStore)
│   ├── auth/                   // AuthRepository (Firebase)
│   ├── repository/             // Station-, Route-, TripObservation-, Journey-, WeatherRepository
│   └── worker/                 // TripLoggingWorker, WorkScheduler
├── domain/
│   ├── model/                  // Station, Route, TripObservation, Journey, Weather, …
│   ├── risk/                   // calculators (see 03)
│   └── usecase/                // GetSafestDepartureUseCase, RecordTripObservationsUseCase
└── ui/
    ├── OpTijdApp.kt            // auth gate + NavDisplay + bottom bar
    ├── navigation/             // NavKeys
    ├── theme/                  // Material 3 theme, risk colours
    ├── components/             // RouteCard, DepartureRow, RiskCard, ReliabilityCard, OfflineBanner, StationPicker, …
    └── screens/<feature>/      // XxxScreen.kt + XxxViewModel.kt per screen
```

## Exam requirement mapping

| Requirement | Where |
|---|---|
| ≥ 5 screens, data passed between them | 8 screens; ids passed via NavKeys (04) |
| Own composables + hoisting | Screen/Content split, `ui/components` (04) |
| Architecture, separation of concerns, UI driven by model, offline-first | This file, README |
| Nav3 | 04 |
| Scrollable list | Routes, Route Detail, Log, station picker (`LazyColumn`) |
| Room, coroutines, ≥ 2 tables with FK, CRUD | 3 tables, CRUD on Routes and Trip Observations (01) |
| Retrofit + Moshi, network check with clear message | 02, `OfflineBanner` |
| Complexity in domain layer | Risk engine (03) |
| Look and feel, ≥ 5 UI element types | Own style on Material 3 (08), custom icon, risk colours; Button, TextField, Switch, Slider, Card, FilterChip, FAB, Icon, Image, TimePicker (04) |
| Readable code | Packages per layer, KDoc on public classes, all UI text in `strings.xml` |
| Firebase auth | 05 |
| Unit tests + coverage | 07 |
| Extra: App Check | 05 |

## Global conventions

- All user-facing text in `res/values/strings.xml`, **in Dutch**. Code, comments and identifiers in English.
- Every public class gets a short KDoc comment explaining its responsibility.
- Times: stored as epoch millis (`Long`), interpreted in zone `Europe/Brussels`. Delays stored as whole **minutes** (`Int`).
- Look and feel follows [08-visual-style.md](08-visual-style.md) (SkyTracker style): light/dark from the system, dynamic colour off.

## Non-goals

- Cloud sync of user data (Firestore etc.).
- Google Sign-In or other auth providers.
- Multi-module build, Hilt.
- Push notifications.
- English translation of the UI (nice-to-have only).
- Per-tab back stacks.
