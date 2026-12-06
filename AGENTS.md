# AGENTS.md (OpTijd Android app)

Instructions for AI assistants (Claude, Gemini in Android Studio, …) working on OpTijd. Read this in full before you write or change code.

## Project

OpTijd is a native Android app for train travellers in Belgium: saved Routes, live Journeys from iRail, a Log of Trip Observations, and a domain-layer risk engine that predicts the Transfer Risk of each Departure. It is the summative assignment of the course *Apps for Android* (Bachelor Toegepaste Informatica, VIVES). This is a school assignment: **the student must be able to explain every line of code**, including code written by AI.

## Read first

1. `docs/Summatieve opdracht.pdf`: the mandatory requirements (Dutch, authoritative). `docs/OpTijd_Projectbeschrijving_v2.docx`: the original project description (Dutch).
2. `docs/specs/00-overview.md` and the spec of the feature at hand: **the specs are the source of truth** for what the app does and how it looks.
3. `GLOSSARY.md`: domain names. Use them in code and in specs.
4. `docs/adr/`: decisions that look surprising without context (e.g. live departures are not stored in Room).
5. `docs/specs/08-visual-style.md` before you build or restyle any UI: the Material 3 theme (colours, fonts, shapes) and the list of app-specific components.

## Sources and precedence

1. **The assignment** is mandatory.
2. **The course codelabs** decide how things are built: Jetpack Compose, ViewModel + StateFlow, Room with coroutines, Retrofit + Moshi, Navigation 3, the *Modern Android App Architecture* guidelines.
3. **The specs** in `docs/specs/` decide behaviour, screens, data and look.
4. **The mockups** in the project description are examples only; a spec wins wherever they differ.

On any other contradiction or gap, ask. Do not invent API fields, endpoints or data. If something does not meet the assignment, tell the student.

## Keep it simple

The student's explicit wish: **just the functionality, no over-engineering.**

- Implement what the specs describe; nothing speculative. Every non-goal in a spec is a deliberate "no".
- Plain solutions first: manual DI (`AppContainer`), one back stack, one `app` module, fakes instead of mocking libraries.
- Do not add a library that `00-overview.md` does not list without proposing and explaining it first.
- No base classes, generic frameworks or layers "for later". Duplication of a few lines is fine.

## Android changes fast: do not trust your training data

Navigation 3, Compose, Material 3, Room, Kover and Firebase change between releases. Before writing code that uses their APIs:

- Check the versions in `gradle/libs.versions.toml` and read the matching docs on developer.android.com / firebase.google.com.
- **Navigation 3** is new and differs completely from Navigation Compose 2.x (`NavHost`, `navController` and routes as strings do not exist there). Use the `navigation-3` skill if available, otherwise the official Nav3 docs and recipes.
- Never answer from memory when an API looks unfamiliar; look it up.

## Commands

```bash
./gradlew assembleDebug          # build
./gradlew test                   # local unit tests (no network needed)
./gradlew connectedAndroidTest   # Room DAO tests on a device/emulator
./gradlew koverHtmlReport        # coverage (target ≥ 80% on the domain package)
./gradlew lint                   # Android lint
```

On Windows use `gradlew.bat` (or `.\gradlew` in PowerShell). Run `test` and `lint` before declaring any task done.

## Architecture rules

- Layers: `ui` → `domain` → `data`, with `di/AppContainer` wiring them (spec 00). Never import `data` types (entities, DTOs, Retrofit, Room) into `ui` or `domain`.
- `domain` is pure Kotlin: no Android imports. Time comes from an injected `Clock`.
- **Room is the single source of truth**; the UI observes `Flow`s from Room. The only exception is live Journeys (ADR 0001).
- One `StateFlow<UiState>` per ViewModel. Screens are split into a stateful `XxxScreen` and a stateless `XxxContent` (state hoisting) with a `@Preview`.
- Repositories are interfaces with one `…Impl`, so tests can use fakes.
- The risk engine formulas and thresholds are in spec 03; do not change a number without updating the spec and asking.

## Always

- Everything visible works completely. Leave out unfinished features, including placeholder buttons.
- **Strings:** all user-facing text in `res/values/strings.xml`, in **Dutch**. No hard-coded UI strings in Kotlin. Code, identifiers and comments in English.
- **Theme rule:** colours and text styles come from `MaterialTheme` (`ui/theme`). Use stock Material 3 components; only app-specific composables go in `ui/components`. Plain `dp` values for spacing and sizes are fine (spec 08).
- No crashes: handle null / missing data, network errors and an empty database. Show errors in the UI (Snackbar, `StateView` with Retry), never only in Logcat.
- Offline: check connectivity, show the `OfflineBanner`, and keep the app usable with local data.
- Use the glossary names (`Route`, `Journey`, `TripObservation`, `Transfer` …). "Connection" only appears inside the iRail DTO layer.
- Every user's data is scoped by Firebase `userId`.
- Accessibility: content descriptions on icon-only controls, 48 dp touch targets, text in `sp`, colour never the only signal.
- Comments: a short KDoc on every public class explaining its responsibility, and a comment wherever the *why* is not obvious (the assignment asks for sufficient comments).
- **The repository is public** (https://github.com/MiroSix/Android-Eindopdracht). Never commit secrets: `google-services.json`, `local.properties`, keystores (`*.jks`, `*.keystore`), signing passwords, API keys, App Check debug tokens, `.env` files. They are in `.gitignore`; keep it that way. Before every commit, check `git status` / `git diff --cached` for secrets and never print secret values in commits, docs, comments or logs. If a secret was ever pushed, tell the student immediately: it must be rotated, deleting the file is not enough.
- iRail and Open-Meteo need no keys. Send only the generic `User-Agent: OpTijd/1.0 (Android)` — never personal data — to external services.
- Respect iRail's limit of 3 requests per second.
- Write tests together with each feature (spec 07), not at the end.

## Way of working

Build in this order, finishing and testing each step before the next:

1. Project setup: Gradle, version catalog, packages, `AppContainer`, theme and shared components (00, 08)
2. Room database and repositories (01)
3. Remote APIs and connectivity (02)
4. Firebase Auth, auth gate, App Check (05)
5. Screens and Navigation 3 (04)
6. Risk engine and the risk breakdown on Route Detail (03), including the worked-example test
7. Background logging (06): **do the verification spike first**
8. Fill test gaps and check coverage (07), finish the README

- Check each feature against the assignment requirements (mapping table in spec 00) when you plan it and when you finish it.
- Test each feature on an emulator, including loading, empty, error and offline states.
- Explain important choices briefly, so the student can defend them.
- When a decision changes, update the spec (and `GLOSSARY.md` / an ADR when relevant) in the same step.
- Do not delete files without asking. Commit or push only when asked. Solo project: commit directly on `main`, no feature branches or pull requests.
- After each step, say what changed, what was tested (and how) and what was not.
