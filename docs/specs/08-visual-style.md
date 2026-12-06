# 08 — Visual style

OpTijd uses **stock Material 3** components, styled only through `MaterialTheme` (`ui/theme`): the OpTijd colour palette, the Sansita / Mulish fonts and rounded shapes. The earlier custom "neo-brutalist" style (offset shadows, thick borders, custom press effects, a second token system) was removed to keep the UI code small (see `docs/ui-simplification-plan.md`).

## Rules

- Colours and text styles come from `MaterialTheme.colorScheme` / `MaterialTheme.typography`. No `Color(…)` literal in a screen or component; the few colours M3 has no slot for are named constants in `ui/theme/RiskColors.kt`.
- Use stock Material 3 components (`FilledTonalButton`, `OutlinedButton`, `TextButton`, `IconButton`, `OutlinedTextField`, `Switch`, `FilterChip`, `Card`, `OutlinedCard`, `ExtendedFloatingActionButton`, `TopAppBar`, `AlertDialog`, `NavigationBar`, …) directly. Only app-specific composables go in `ui/components`.
- Plain `dp` values for spacing and sizes are fine (16 dp screen padding, 8 dp between list rows, content max width 600 dp on tablets).
- Light and dark theme, following the system setting (no theme setting in the app). Dynamic colour **off**.

## Colours (`ui/theme/Color.kt`)

| M3 slot | Light | Dark | Use |
|---|---|---|---|
| `background`, `surface` | `#FFFFFF` | `#141414` | screen background, dialogs |
| `surfaceContainer*` | `#F4F5F6` | `#232323` | cards, list rows, bottom bar |
| `onBackground`, `onSurface` | `#000000` | `#F2F2F2` | main text, icons |
| `onSurfaceVariant` | `#596170` | `#B4BAC5` | secondary text, captions, inactive tab |
| `primary` | `#000000` | `#F2F2F2` | text buttons, switches, pickers, spinners |
| `secondary` | `#000000` | `#F2F2F2` | selected tab label |
| `primaryContainer`, `secondaryContainer` | `#ADD3FF` (blue) | same | FAB, tonal buttons, selected tab indicator, selected chips |
| `tertiary` | `#FFF2B1` (yellow) | same | offline banner, "too little data" tile |
| `outline` | `#000000` | `#F2F2F2` | text field and outlined-card borders |
| `outlineVariant` | `#9F9F9F` | `#8A8A8A` | subtle borders |
| `error` | `#B91C1C` | `#F87171` | delays, errors, missed transfer |

The pastel container colours are the same in both themes and always carry black text.

### Extra colours (`ui/theme/RiskColors.kt`)

| Name | Value | Use |
|---|---|---|
| risk Low (< 20%) | `#BEFAC4` | risk chip fill |
| risk Medium (20–50%) | `#FFF2B1` | risk chip fill |
| risk High (> 50%) | `#FFA7A7` | risk chip fill |
| risk Unknown ("?") | `surface` | risk chip fill, so it stands out on a card |
| `SafestPink` | `#F5D1FD` | the Safest Departure row |
| `OnPastel` | `#000000` | text on every pastel fill, both themes |
| `positiveColor` | `#15803D` / `#4ADE80` | "on time" text (light / dark); provided by `OpTijdTheme` |

Colour is never the only signal: the risk chip always shows the percentage and TalkBack reads the band name; the Safest Departure has a "Veiligste keuze" label as well as the pink fill; delays are shown as text ("+3'", "Afgeschaft").

## Typography (`ui/theme/Type.kt`)

Fonts are bundled in `res/font/` (Google Fonts, OFL licence in `docs/licenses/`):

- **Sansita** Bold / ExtraBold — headings, screen titles, big numbers.
- **Mulish** Regular / Bold / ExtraBold — everything else. Only published as a variable font, so `mulish_variable.ttf` is bundled once and each weight is picked via the `wght` axis (`FontVariation`, API 26+).

| M3 slot | Font | Size | Used for |
|---|---|---|---|
| `displaySmall` | Sansita ExtraBold | 32 sp | big risk % |
| `headlineSmall` | Sansita Bold | 26 sp | Login title |
| `titleLarge` | Sansita Bold | 20 sp | top bar, card titles, section titles |
| `titleMedium` | Mulish Bold | 16 sp | row titles, delays |
| `bodyLarge` | Mulish Regular | 16 sp | body text |
| `bodySmall` | Mulish Regular | 13 sp | captions, row subtitles |
| `labelLarge` | Mulish ExtraBold | 16 sp | buttons |
| `labelMedium` | Mulish Bold | 14 sp | field group labels, chips, tile labels |
| `labelSmall` | Mulish Bold | 12 sp | bottom bar |

Text sizes are in `sp` and text containers have no fixed heights, so text grows with the system font size.

## Shapes (`ui/theme/Theme.kt`)

Rounded: 12 dp for small parts (text fields, `extraSmall` / `small`), 16 dp for cards and dialogs (`medium` / `large`). Buttons, chips, FAB and risk chips keep the M3 pill shape.

## App-specific components (`ui/components`)

| Component | What it shows |
|---|---|
| `RouteCard` | a Route in My Routes |
| `DepartureRow` | a live Journey with delay and `RiskChip`; pink when it is the Safest Departure |
| `TripObservationRow` | a Trip Observation in the Log |
| `RiskChip` | a Transfer Risk as a pill in its band colour |
| `RiskCard`, `RiskSteps` | the risk breakdown in the Route Detail dialog |
| `ReliabilityCard` | the Reliability tiles of a Route |
| `OfflineBanner` | yellow strip while offline |
| `StateView`, `ErrorView`, `LoadingView` | empty, error (with Retry) and loading states |
| `StationPicker` | Station search field with suggestions |
| `OpTijdTimePickerDialog`, `OpTijdDatePickerDialog` | M3 pickers in a dialog with OK / Annuleren |
| `Formatting`, `MessageEffect` | time/date/delay formatting; one-time Snackbar messages |

## App icon

Adaptive icon: pastel blue background with a black outlined train glyph, plus a monochrome layer for themed icons (`res/mipmap-*`, `ic_launcher_foreground`). The same foreground is the logo on the Login screen, on a `primaryContainer` circle. Icons in the app are Material Symbols (`material-icons-extended`, Rounded); the selected tab has a filled icon and the others an outlined one.

## Accessibility

- Content descriptions on icon-only controls (`IconButton` + `Icon(contentDescription = …)`).
- 48 dp touch targets (stock M3 components meet this; switch rows use `Modifier.toggleable` on the whole row).
- Text in `sp` through the theme typography.
- Colour never the only signal (see above).
