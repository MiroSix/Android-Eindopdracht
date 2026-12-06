# OpTijd

Android app for train travellers in Belgium: save your regular routes, follow live departures, build a personal log of how your trains ran, and get a prediction of the risk of missing your transfer.

Exam project *Apps for Android* — Bachelor Toegepaste Informatica, VIVES.

## Architecture

Offline-first, following Google's *Modern Android App Architecture*:

```
UI (Compose) → ViewModel (StateFlow) → use cases / calculators (domain) → repositories → Room / DataStore / Retrofit
```

- **Room is the single source of truth**; the UI observes Room via `Flow`. Network data is written to Room before it is shown — except live departures, which are kept in memory ([ADR 0001](docs/adr/0001-live-departures-not-persisted.md)).
- **Domain layer** is pure Kotlin and contains the risk engine (4 calculators combining history, live iRail data and Open-Meteo weather).
- **Separation of concerns:** one package per layer (`ui`, `domain`, `data`, `di`); repositories behind interfaces; manual dependency injection in `AppContainer`.
- **UI driven by a model:** each screen renders one immutable `UiState`; composables are stateless with hoisted state.

Details: [docs/specs](docs/specs/00-overview.md) · Terminology: [GLOSSARY.md](GLOSSARY.md) · Decisions: [docs/adr](docs/adr)

## Tech stack

Kotlin · Jetpack Compose · Material 3 · Navigation 3 · Room · DataStore · Retrofit + Moshi · WorkManager · Firebase Authentication · Firebase App Check · JUnit / Turbine / MockWebServer / Kover

## Data sources

- [iRail](https://docs.irail.be) — stations, connections, live delays
- [Open-Meteo](https://open-meteo.com/en/docs) — hourly weather forecast and recent past

Fonts: [Sansita](https://fonts.google.com/specimen/Sansita) and [Mulish](https://fonts.google.com/specimen/Mulish), SIL Open Font License ([docs/licenses](docs/licenses)).

## Setup

1. Clone the repository and open it in Android Studio.
2. Create a Firebase project, add an Android app with package `be.vives.optijd`, and enable **Email/Password** sign-in.
3. Download `google-services.json` into `app/` (it is gitignored). The build fails without it.
4. App Check: enable Play Integrity for the app. For debug builds, run the app once, copy the debug token from Logcat and add it under *App Check → Manage debug tokens*.
5. Run the `app` configuration.

## Tests

```
./gradlew test                 # unit tests (no network needed)
./gradlew connectedAndroidTest # Room DAO tests (device/emulator)
./gradlew koverHtmlReport      # coverage report → app/build/reports/kover/html
```

- **Unit tests** (`app/src/test`): every risk engine calculator, including the worked example of [spec 03](docs/specs/03-risk-engine.md); the use cases (safest Departure, background logging); every ViewModel; the iRail and Open-Meteo repositories against **MockWebServer** with trimmed real JSON responses in `src/test/resources`.
- **Hand-written fakes** for the repositories (`src/test/.../fake`) instead of a mocking library; connectivity is a `MutableStateFlow<Boolean>`; time comes from a fixed `Clock` in Europe/Brussels.
- **Instrumented tests** (`app/src/androidTest`): Room DAOs on an in-memory database — cascade delete, foreign key `RESTRICT` on Station, duplicate Trip Observations, and every query scoped to the user.
- **Coverage** (Kover): the target is ≥ 80 % line coverage on the `domain` package; it is currently about 99 % (the only missed lines are constant declarations). There is no target for the UI.

Test plan: [spec 07](docs/specs/07-testing.md).
