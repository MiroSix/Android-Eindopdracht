# UI simplification plan

**Audience:** an agent with no earlier context. Read `AGENTS.md` first. Its rules still hold, except where this plan explicitly changes them (see "Rule and spec changes").

**Student decision (2026-12-06):** the student has approved this plan. Where it contradicts a spec, this plan wins, and the spec must be updated in the same step.

## Why

The app is ~8,000 lines in 105 Kotlin files. **73% of it is UI** (`ui/`: 52 files, 5,858 lines), and that feels like far too much for what the app shows. An analysis found three causes:

1. **A copied design system that rebuilds Material 3.**
   - Spec 08 (the "SkyTracker" neo-brutalist style) asks for hard offset shadows, buttons that "push in" when pressed, 2 dp / 3 dp focus borders, no ripple, and similar details. Stock Material 3 can't do these, so almost every M3 component got a custom wrapper (`OpTijdButton`, `OpTijdTextField`, `OpTijdSwitch`, …).
   - A second token system (`OpTijdTheme.colors/typography/dimens`) runs next to `MaterialTheme`.
   - A "no dp literal in a screen" rule turns every `16.dp` into `dimens.spacingLg`.
2. **More screens than the content needs.**
   - Insights repeats Route Detail's work: it reloads Journeys and forecasts, reruns the risk engine, and needs an in-memory Journey cache just to find the tapped departure again.
   - Settings holds only two rarely-changed options and logout.
3. **Editor plumbing.**
   - Each editor has one ViewModel function and one `Content` parameter per field. The Trip Observation editor's `Content` takes 12 callbacks.

**Goal:** a smaller, plainer UI with the same functionality, which the student can explain line by line.
- **Target:** about 33 UI files and about 4,000 lines.
- **Functionality removed on purpose:** the custom visual style, the configurable minimum transfer time, and the auto-logging on/off switch. Nothing else.

## Out of scope

Do **not** change these in this task:
- the risk engine (`domain/risk`, the formulas and thresholds in spec 03)
- the data layer, except for removing DataStore and `JourneyRepository.lastJourneys`
- the Room schema
- background-logging logic, other than dropping its on/off switch
- Login behaviour

---

## Change 1: remove the Settings screen and DataStore

**Result:** the minimum transfer time `m` becomes a fixed constant of 2 minutes. Background logging always runs while a user is signed in. Logout moves to the Routes top bar.

1. Add one domain constant, e.g. `const val MIN_TRANSFER_MINUTES = 2` with KDoc, in `domain/model`. It replaces every `settings.minTransferMinutes`, in:
   - `RecordTripObservationsUseCase`
   - `RouteDetailViewModel`
   - `TripObservationEditorViewModel`
   - (`InsightsViewModel` is deleted in change 2)
2. Delete these files:
   - `data/settings/SettingsRepository.kt`
   - `data/settings/SettingsRepositoryImpl.kt`
   - `domain/model/Settings.kt`
   - `ui/screens/settings/SettingsScreen.kt`
   - `ui/screens/settings/SettingsViewModel.kt`
   - tests: `SettingsRepositoryImplTest.kt`, `SettingsViewModelTest.kt`, `fake/FakeSettingsRepository.kt`, `data/settings/InMemoryPreferencesDataStore.kt`
3. Remove the settings-related code:
   - In `AppContainer`: the `settingsDataStore` delegate and `settingsRepository`.
   - In `RecordTripObservationsUseCase`: the settings constructor parameter.
   - The DataStore dependency in `gradle/libs.versions.toml` and `app/build.gradle.kts`.
4. In `OpTijdApplication.keepWorkerScheduled()`: schedule the worker when `currentUserId != null`, and cancel it otherwise. There is no `combine` with settings any more.
5. Navigation:
   - Remove the `Settings` NavKey and its entry.
   - The bottom bar keeps two tabs: Routes and Log.
6. Routes screen: add a logout `IconButton` to the top bar.
   - Give it a content description from `strings.xml`.
   - `RoutesViewModel` gets `onSignOut()`, which calls `authRepository.signOut()`.
   - The auth gate in `OpTijdApp` already switches to Login after sign-out.
   - Showing the account email and the app version (both were on Settings) is dropped.
7. Remove strings that are no longer used.

## Change 2: fold Insights into Route Detail

**Result:** tapping a Departure on Route Detail opens its risk breakdown in a dialog or modal bottom sheet on the same screen. The Reliability tiles are already on Route Detail.

1. `RouteDetailViewModel` / `RouteDetailUiState`:
   - Add the selected departure to the state, e.g. `selected: DepartureRisk?`.
   - Add `onDepartureClick(departure)` and `onDismissDeparture()`.
   - Only departures with a non-null `breakdown` can be tapped. A Direct Route has none.
2. `RouteDetailScreen`:
   - When `selected != null`, show the breakdown with the existing `RiskCard` / `RiskSteps` composables (`ui/components/RiskCard.kt`).
   - Also show the Safest Departure hint, which Insights showed when it is a different departure.
3. Remove the "Inzichten" button and the `onInsights` parameter from `ReliabilityCard`.
4. Delete these files:
   - `ui/screens/insights/InsightsScreen.kt`
   - `ui/screens/insights/InsightsViewModel.kt`
   - `InsightsViewModelTest.kt`
5. Remove Insights wiring:
   - the `Insights` NavKey and its entry in `OpTijdApp`
   - `Insights` from the bottom-bar tab mapping
6. Remove the Journey cache, which only Insights needed:
   - `JourneyRepository.lastJourneys` and the `ConcurrentHashMap` in `JourneyRepositoryImpl`
   - the matching parts of `FakeJourneyRepository` and `JourneyRepositoryImplTest`
   - `RouteDetailViewModel` then starts with `journeys = null`
7. Move the useful assertions from `InsightsViewModelTest` into `RouteDetailViewModelTest` (selecting a departure exposes its breakdown; a Direct Route has none).
8. Remove strings that are no longer used.

Screen count goes from 8 to 6: Login, Routes, Route Editor, Route Detail, Log, Trip Observation Editor. The assignment needs ≥ 5. Data is still passed between screens through NavKey ids.

## Change 3: plain Material 3 instead of the custom design system

**Result:** stock Material 3 components, styled only through `MaterialTheme`:
- `ColorScheme`: keep the current OpTijd palette values (light + dark, dynamic colour off).
- `Typography`: keep the Sansita / Mulish fonts in `res/font`.
- `Shapes`: rounded.

There are no offset shadows, custom borders or custom press effects any more. The custom fonts, colours, risk colours and app icon remain as the app's look and feel.

1. **Theme (`ui/theme`):**
   - Keep `Theme.kt`, `Color.kt` and `Type.kt`, each as plain M3 definitions: a `lightColorScheme` / `darkColorScheme`, a `Typography`, and `Shapes`.
   - Keep the three risk colours (`RiskColors.kt`). M3 has no slot for them; it may stay a small `CompositionLocal` or a function that takes `isSystemInDarkTheme()`, whichever is simpler.
   - Delete `OffsetShadow.kt` and `Dimens.kt`.
   - Delete the `OpTijdColors` class and the `OpTijdTheme` object. Screens use `MaterialTheme.colorScheme` / `MaterialTheme.typography`.
2. **Delete these wrappers and use the stock component at every call site:**

   | Delete | Use |
   |---|---|
   | `OpTijdButton` | `Button` / `OutlinedButton` / `TextButton` (loading: `enabled = false` + a small `CircularProgressIndicator`) |
   | `OpTijdCard` | `Card` / `OutlinedCard` |
   | `OpTijdChip`, `DayChips` | `FilterChip` (inline in the Route editor) |
   | `OpTijdFab` | `FloatingActionButton` / `ExtendedFloatingActionButton` |
   | `OpTijdIconButton` | `IconButton` + `Icon(contentDescription = …)` |
   | `OpTijdSlider` | (only used by Settings: gone with change 1) |
   | `OpTijdSwitch`, `SwitchRow` | `Switch` in a `Row`, or `ListItem(trailingContent = { Switch(…) })` |
   | `OpTijdTextField`, `ErrorText` | `OutlinedTextField(label, isError, supportingText, trailingIcon)` |
   | `OpTijdConfirmDialog` | `AlertDialog` |
   | `OpTijdTopBar` | `TopAppBar` (with a back `IconButton` where needed) |
   | `ListRow` | `ListItem` or `Card { Row { … } }` |
   | `StatTile` | a small private composable inside `ReliabilityCard` (or plain `Text`s in a `Card`) |

3. **Keep these app-specific components, simplified to stock M3 inside:**
   - `RouteCard`, `DepartureRow`, `TripObservationRow`
   - `RiskChip`, `RiskCard`, `ReliabilityCard`
   - `OfflineBanner`, `StateView` (+ `ErrorView`, `LoadingView`)
   - `StationPicker`, `PickerDialogs`, `Formatting`, `MessageEffect`
   - Merge where a file becomes trivial.
4. **Accessibility rules still apply:**
   - content descriptions on icon-only controls
   - 48 dp touch targets (M3 components already meet this)
   - text sizes in `sp` through the theme typography
   - the risk percentage always shown next to the risk colour
5. Every `@Preview` keeps working. Previews of deleted components are deleted.

## Change 4: one form callback per editor

**Result:** the Route Editor and the Trip Observation Editor each get a single `onFormChange: (Form) -> Unit` instead of one callback per field. This is still state hoisting.

1. `RouteEditorViewModel` and `TripObservationEditorViewModel`:
   - Replace the per-field `onXxxChange` functions with one `onFormChange(form: XxxForm)`.
   - Keep the event functions that do more than copy a value: `onStationQueryChange` / `onStationSelected` (the search must react to them), `onSave`, `onDelete`, `onMessageShown`.
2. The `XxxContent` composables call `onFormChange(form.copy(vehicleId = it))` and so on.
3. Keep per-field validation errors (`RouteFormErrors`, `ObservationFormErrors`). Their behaviour doesn't change.
4. Update both ViewModel tests to use `onFormChange`.

---

## Rule and spec changes (same step as the code)

- **`AGENTS.md`, "Theme rule":** replace it with:
  > Colours and text styles come from `MaterialTheme` (`ui/theme`). Use stock Material 3 components; only app-specific composables go in `ui/components`. Plain `dp` values for spacing and sizes are fine.
  - Also update point 5 of "Read first", which says to read spec 08 before any UI work.
- **`docs/specs/08-visual-style.md`:** rewrite it short. It should cover:
  - Material 3 with the OpTijd palette (keep the colour values and the light/dark tables)
  - the Sansita / Mulish fonts
  - the risk colours
  - rounded shapes
  - the list of app-specific components
  - Remove the SkyTracker material: offset shadows, borders, press behaviour, the component-by-component specs.
- **`docs/specs/04-screens-navigation.md`:**
  - 6 screens and a 2-tab bottom bar
  - the departure breakdown on Route Detail
  - logout on Routes
  - Settings and Insights removed
  - editors use `onFormChange`
- **`docs/specs/00-overview.md`:**
  - tech stack: remove DataStore
  - package layout: remove `data/settings`
  - exam mapping table: 6 screens. For "≥ 5 UI element types": Button, TextField, Switch, Card, FilterChip, FAB, Icon, Image, TimePicker. Slider is gone.
- **`docs/specs/01-data-model.md`:** remove the DataStore settings section. `m` is a constant.
- **`docs/specs/03-risk-engine.md`:**
  - `m` is the fixed constant (2 min), not a setting
  - remove references to the Insights screen
  - formulas unchanged
- **`docs/specs/06-background-logging.md`:** the worker runs whenever someone is signed in. There is no on/off switch.
- **`docs/specs/07-testing.md`:** remove the deleted test classes.
- **`GLOSSARY.md`, `README.md`:** remove or adjust mentions of Insights, Settings, DataStore and the SkyTracker style. Use `grep` to find them.

## Order of work

Do the changes in order 1 → 2 → 3 → 4. Removing screens first means fewer screens to restyle. After each change:

1. Run `.\gradlew test` and `.\gradlew lint` (Windows: `gradlew.bat`), and fix any failures.
2. Run `.\gradlew assembleDebug`.
3. Check on an emulator: login/logout, Routes, Route editor, Route Detail (departure breakdown dialog, offline banner), Log, Trip Observation editor, in light and dark mode. Kill the emulator afterwards.
4. Update the specs listed above for that change.
5. Report what changed, what was tested and how, and what was not tested.

Do not delete files that this plan doesn't list without asking. Commit only when the student asks. When done, report the new file and line counts of `ui/` (baseline: 52 files, 5,858 lines).
