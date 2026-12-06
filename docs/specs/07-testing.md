# 07 — Testing

## Stack

- JUnit 4, `kotlinx-coroutines-test` (`runTest`, `StandardTestDispatcher`, a `MainDispatcherRule`), Turbine for Flows.
- **Hand-written fakes**, no mocking library: `FakeRouteRepository`, `FakeTripObservationRepository`, `FakeJourneyRepository`, `FakeWeatherRepository`, `FakeAuthRepository`, `FakeStationDao` — in `src/test/.../fake`. Connectivity is a `MutableStateFlow<Boolean>` passed as `isOnline`.
- MockWebServer for Retrofit APIs, with JSON fixtures in `src/test/resources/irail/*.json` and `openmeteo/*.json` (real responses, trimmed).
- Fixed `Clock` (`Clock.fixed(...)`, zone Europe/Brussels) wherever time matters.
- Kover for coverage: `./gradlew koverHtmlReport`. Target **≥ 80 % line coverage on `be.vives.optijd.domain`**; no target for UI.

## Local unit tests (`src/test`)

| Class under test | Cases |
|---|---|
| `TransferRiskCalculator` | smoothing formula; recency weights (old observation weighs less); hour-slot filtering; cancelled counts as missed; shift applied; skipped with < 5 |
| `WeatherImpactCalculator` | category thresholds; Δ per category; clamp ≥ 0; largest Δ chosen; too little data → 0 |
| `LiveDelayEstimator` | similarity ±1 min; α at t = 0, 30, 60, 90; skipped with < 5 |
| `ChronicLatenessCalculator` | last 20 only; c clamp 0–0.5; pRoute = 0 edge case; skipped with < 5 |
| `ReliabilityCalculator` | on-time share, average, P90 nearest-rank, cancelled excluded from delay stats, null with < 5 |
| `GetSafestDepartureUseCase` | **worked example from 03** (60.0% vs ~6%, safest = 07:12); Direct Route → no breakdown; cancelled → 100%; step 1 skipped → null risk; final clamp ≤ 100% |
| `RecordTripObservationsUseCase` | see 06 |
| iRail mappers / `JourneyRepositoryImpl` (MockWebServer) | see 02 |
| `WeatherRepositoryImpl` (MockWebServer) | hourly arrays mapped; correct hour picked |
| `LoginViewModel` | validation; success; error mapping |
| `RoutesViewModel` | lists only current user's Routes; caches Stations when online; logout signs out |
| `RouteEditorViewModel` | validation rules (form changed through `onFormChange`); save creates/updates; delete |
| `RouteDetailViewModel` | offline → no refresh, reliability still shown; online → risks and safest in state; tapping a Departure exposes its breakdown until dismissed; a Direct Route has none |
| `LogViewModel` | route filter |
| `TripObservationEditorViewModel` | missed transfer computed live; Direct Route hides transfer fields |

## Instrumented tests (`src/androidTest`)

- DAO tests with `Room.inMemoryDatabaseBuilder`: cascade delete Route → observations; FK `RESTRICT` on Station; unique key dedupe; user scoping of queries.
- Optional: one Compose UI test for the Login screen validation.

## Acceptance criteria

- `./gradlew test` passes with no network access.
- Kover report shows ≥ 80 % on the domain package.
