# 04 — Screens and navigation

## Navigation 3

Destinations are `@Serializable` data objects/classes implementing `NavKey` (`ui/navigation/NavKeys.kt`):

```kotlin
@Serializable data object Login : NavKey
@Serializable data object Routes : NavKey
@Serializable data class RouteEditor(val routeId: Long? = null) : NavKey
@Serializable data class RouteDetail(val routeId: Long) : NavKey
@Serializable data class Insights(val routeId: Long, val vehicleId: String? = null, val scheduledDeparture: Long? = null) : NavKey
@Serializable data object Log : NavKey
@Serializable data class TripObservationEditor(val observationId: Long? = null, val routeId: Long? = null) : NavKey
@Serializable data object Settings : NavKey
```

- **One back stack:** `rememberNavBackStack(...)` in `OpTijdApp`, rendered by `NavDisplay` with an `entryProvider { entry<Key> { … } }`.
- Decorators: `rememberSaveableStateHolderNavEntryDecorator()` and `rememberViewModelStoreNavEntryDecorator()` so each entry gets its own ViewModel scope. ViewModels receive the key's ids through their factory.
- **Bottom bar** (`NavigationBar`) with 3 tabs: **Trajecten** (Routes), **Logboek** (Log), **Instellingen** (Settings). Tapping a tab replaces the back stack with `[tabRoot]`. The bar is visible only when the top entry is a tab root, Route Detail or Insights.
- **Auth gate:** `OpTijdApp` collects `authRepository.currentUserId`. When null the back stack is reset to `[Login]`; when it becomes non-null it is reset to `[Routes]`. No bottom bar on Login.
- Back from a tab root exits the app.

## Composable conventions

- Each screen: `XxxScreen(viewModel, onNavigate…)` (stateful, collects `uiState` with `collectAsStateWithLifecycle()`) → `XxxContent(state, onEvent…)` (stateless, previewable).
- Each ViewModel exposes one `StateFlow<XxxUiState>` (data class) and public functions for user events. Errors as `@StringRes Int? message` + `onMessageShown()`, shown once as a Snackbar.
- Editor forms (Route, Trip Observation) are a plain data class in the ViewModel's `MutableStateFlow`. They survive rotation (the ViewModel does); they are not kept across process death (deliberately: rare, and not worth the extra code).
- Shared stateless components in `ui/components`: `RouteCard`, `DepartureRow`, `RiskChip`, `RiskCard`, `ReliabilityCard`, `OfflineBanner`, `StationPicker`, `DayChips`, `TripObservationRow`, `EmptyState`.
- Each screen has at least one `@Preview` of its Content.

## Screens

### 1. Login / Register — `Login`
- App logo (`Image`), email `TextField`, password `TextField` (visual transformation), primary `Button` (Inloggen / Registreren), `TextButton` to toggle mode, `TextButton` "Wachtwoord vergeten?" (sends reset mail to entered email).
- Validation: email non-empty and contains `@`, password ≥ 6 chars. Loading indicator while busy. Firebase errors as Dutch messages.
- On success the auth gate navigates; the screen does not navigate itself.

### 2. My Routes — `Routes` (tab root)
- `LazyColumn` of `RouteCard`: label, "Van → Naar (via X)", travel days, window "07:00–09:00".
- `FloatingActionButton` → `RouteEditor()`. Tap card → `RouteDetail(id)`.
- Empty state with text and illustration icon.
- On first open calls `StationRepository.ensureStationsCached()` (when online).

### 3. Route Editor — `RouteEditor(routeId?)`
- `TextField` label; `StationPicker` for from, to (TextField + filtered `LazyColumn`/dropdown, local search on Room).
- `Switch` "Met overstap" shows a third `StationPicker` for transfer.
- `DayChips`: 7 `FilterChip`s for travel days.
- Window start/end via Material 3 `TimePicker` dialogs.
- Save `Button`; in edit mode a delete icon in the top bar with confirm `AlertDialog` ("Alle ritten van dit traject worden ook verwijderd").
- Validation (inline error texts): label non-empty, from ≠ to, transfer ≠ from/to, ≥ 1 day, start < end, window ≤ 3 h.
- If the station table is empty and offline: `OfflineBanner` and save disabled.
- Save/delete → pop back stack (delete pops to `Routes`).

### 4. Route Detail — `RouteDetail(routeId)`
- Top bar: label, edit icon → `RouteEditor(routeId)`.
- `OfflineBanner` when offline.
- `ReliabilityCard` (from Room, works offline) with a "Inzichten" button → `Insights(routeId)`.
- Live Journeys (`LazyColumn` of `DepartureRow`): departure time, train, delay (+3'), platform, cancelled marker, and for transfer Routes a `RiskChip` (percentage + band colour, or "?" when too little data). The Safest Departure row is highlighted with a label "Veiligste keuze".
- Refresh `IconButton` (and auto-refresh on open when online). Offline: text "Live gegevens niet beschikbaar" instead of the list.
- Tap a row → `Insights(routeId, vehicleId, scheduledDeparture)`.
- ViewModel: combines route Flow, observations Flow, settings Flow, isOnline; on refresh loads Journeys + forecast and runs `GetSafestDepartureUseCase`.

### 5. Log — `Log` (tab root)
- Row of `FilterChip`s: "Alle" + one per Route.
- `LazyColumn` of `TripObservationRow`, newest first: date + time, route label, train, delay, ✓/✗ for missed transfer, cancelled marker, small icon when manual.
- FAB → `TripObservationEditor()`; tap row → `TripObservationEditor(id)`.
- Empty state explaining auto-logging.

### 6. Trip Observation Editor — `TripObservationEditor(observationId?, routeId?)`
- Route dropdown (`ExposedDropdownMenuBox`), train number `TextField`, date + scheduled time pickers, delay fields (number keyboard): departure delay, arrival delay, connecting departure delay (hidden for Direct Route), transfer time S (hidden for Direct Route), platform `TextField`, `Switch` "Afgeschaft".
- Read-only computed "Aansluiting gemist: ja/nee" updated live.
- Weather is fetched on save of a **new** observation when online (fields left null otherwise); an edited observation keeps its stored weather. Not editable.
- Save `Button`; delete icon in edit mode with confirm dialog. Validation: Route chosen, train non-empty, delays integers in −5…300, transfer time S an integer ≥ 0. The train number is stored without spaces and in capitals ("ic 1832" → `IC1832`), so it matches iRail's short names.
- New observations get `isManual = true`; editing an auto-logged one keeps `isManual = false`.

### 7. Insights — `Insights(routeId, vehicleId?, scheduledDeparture?)`
- `ReliabilityCard`: % op tijd, gemiddelde vertraging, P90, % afgeschaft, aantal ritten; "Te weinig gegevens" if null.
- If a Departure is given and the Route has a transfer: looks up the Journey in `JourneyRepository`'s in-memory list (refreshes if missing and online) and shows a `RiskCard` with the final risk and band, followed by one card per step: value, sample size, and a Dutch one-line explanation (e.g. "Regen voorspeld: historische vertraging +1,8 min") or "Overgeslagen: te weinig gegevens (3 ritten)".
- Shows the Safest Departure of the current list if it differs from the selected one.
- Without a Departure, or for a Direct Route: Reliability only.

### 8. Settings — `Settings` (tab root)
- `Slider` minimum transfer time 0–10 min (steps of 1) with value label.
- `Switch` auto-logging (schedules/cancels the worker, see 06).
- Logged-in email (`Text`) and logout `OutlinedButton`.
- App version text.

## Look and feel

- All styling follows [08-visual-style.md](08-visual-style.md): pastel fills, thick outlines, hard offset shadows, Sansita + Mulish, via shared components in `ui/components`.
- Risk chips use the pastel band colours from 08; the Safest Departure row is a highlighted (pink) card.
- UI element types used: Button, OutlinedButton, TextButton, IconButton, TextField, Switch, Slider, FilterChip, Card, FAB, Icon, Image, TimePicker, AlertDialog, NavigationBar, LazyColumn, Snackbar.

## Acceptance criteria

- All 8 screens reachable; ids passed via NavKeys; back behaves as described.
- Rotation keeps the back stack and form input; process death keeps the back stack (`rememberNavBackStack`).
- No hard-coded user-facing strings in Kotlin.
