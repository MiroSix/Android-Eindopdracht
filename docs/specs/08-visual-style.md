# 08 — Visual style

OpTijd copies the look of the student's earlier **SkyTracker** app (React Native / Expo, `C:\SkyTracker Eindopdracht\frontend`). This file captures that style completely so **nobody needs to open the SkyTracker project again**. The source of truth there was its code (`src/theme/*.js`, `src/components/*.js`) and spec 01, **not** its `docs/mockups/` (outdated dark/yellow drafts; ignore them).

The style ("based on minutecryptic.com"): **playful neo-brutalism** — flat pastel fills, thick solid outlines, hard offset shadows without blur, pill-shaped buttons and chips, a chunky display font for headings. It must not look like a default Material app.

## Rules

- **Theme tokens are the only source** of colours, fonts, sizes, radii, border widths and shadows. Screens never contain a `Color(…)`, `dp` radius/border literal or font family; they use `OpTijdTheme` tokens or a shared component in `ui/components`.
- Material 3 composables are still used (exam requirement: Button, Switch, Slider, TextField, …) but always through thin wrappers or with a style from the theme, so the look is defined in one place.
- Light and dark theme, following the system setting (no theme setting in the app). Dynamic colour **off**.

## Colours (`ui/theme/Color.kt`)

| Token | Light | Dark | Use |
|---|---|---|---|
| `background` | `#FFFFFF` | `#141414` | screen background, inputs, unselected chips, dialogs |
| `card` | `#F4F5F6` | `#232323` | cards, list rows, tiles, secondary button |
| `text` | `#000000` | `#F2F2F2` | main text, icons |
| `textSecondary` | `#596170` | `#B4BAC5` | labels, captions, inactive tab |
| `textMuted` | `#9F9F9F` | `#8A8A8A` | **only** placeholders and disabled controls |
| `outline` | `#000000` | `#F2F2F2` | all borders and offset shadows |
| `accentBlue` | `#ADD3FF` | same | primary action, selected chip/tab indicator, Switch/Slider active |
| `accentBlueLight` | `#D5E8FF` | same | subtle highlight |
| `accentPink` | `#F5D1FD` | same | highlighted card (**Safest Departure**), accent button |
| `accentYellow` | `#FFF2B1` | same | warnings: offline banner, "too little data", medium risk |
| `accentGreen` | `#BEFAC4` | same | low risk chip, on-time |
| `accentRed` | `#FFA7A7` | same | high risk chip, danger button, cancelled |
| `onAccent` | `#000000` | `#000000` | text/icons on **any** pastel accent, in both themes |
| `positive` | `#15803D` | `#4ADE80` | coloured text: on time, "0'" delay |
| `negative` | `#B91C1C` | `#F87171` | coloured text: delays, errors, missed transfer |
| `overlay` | `#80000000` | `#B3000000` | dialog scrim |

Pastel accents are identical in both themes and always carry black text. `positive`/`negative`/`textSecondary` meet WCAG AA (4.5:1) on `card` and `background` in both themes.

**Material 3 `ColorScheme` mapping** (so stock components pick up the style): `primary = accentBlue`, `onPrimary = onAccent`, `secondary = accentPink`, `onSecondary = onAccent`, `tertiary = accentYellow`, `background/surface = background`, `onBackground/onSurface = text`, `surfaceVariant / surfaceContainer* = card`, `onSurfaceVariant = textSecondary`, `outline = outline`, `outlineVariant = outline`, `error = negative`, `scrim = overlay`.

### Risk colours (replaces generic green/orange/red)

| Band | Chip fill | Text |
|---|---|---|
| Low (< 20%) | `accentGreen` | `onAccent` |
| Medium (20–50%) | `accentYellow` | `onAccent` |
| High (> 50%) | `accentRed` | `onAccent` |
| Unknown ("?") | `card` | `text` |

Colour is never the only signal: the chip always shows the percentage, and the band name is in the content description; the Safest Departure has a "Veiligste keuze" label as well as the pink fill.

## Typography (`ui/theme/Type.kt`)

Fonts are bundled as resources in `res/font/` (Google Fonts, OFL licence; no downloadable-fonts setup):

- **Sansita** Bold (700) and ExtraBold (800) — headings, screen titles, big numbers (risk %, stats)
- **Mulish** Regular (400), Bold (700), ExtraBold (800) — everything else. Google Fonts only publishes Mulish as a variable font, so `res/font/mulish_variable.ttf` is bundled once and each weight is selected via the `wght` axis (`FontVariation`, API 26+).

Licences (OFL) are in `docs/licenses/`.

| Style | Font | Size | M3 slot |
|---|---|---|---|
| `display` | Sansita ExtraBold | 32 sp | `displaySmall` (big risk %) |
| `title` | Sansita Bold | 26 sp | `headlineSmall` (screen title) |
| `heading` | Sansita Bold | 20 sp | `titleLarge` (top bar, card titles, dialog title) |
| `body` | Mulish Regular | 16 sp | `bodyLarge` |
| `bodyBold` | Mulish Bold | 16 sp | `titleMedium` (row titles) |
| `button` | Mulish ExtraBold | 16 sp | `labelLarge` |
| `label` | Mulish Bold | 14 sp | `labelMedium` (field labels, chips, tile labels) |
| `caption` | Mulish Regular | 13 sp | `bodySmall` |
| `tabLabel` | Mulish Bold | 12 sp | `labelSmall` (bottom bar) |

Use `sp` everywhere and no fixed heights on text containers, so text grows with the system font size without clipping.

## Shapes, borders, spacing (`ui/theme/Dimens.kt`)

| Token | Value |
|---|---|
| radius `card` | 16 dp (cards, rows, tiles, dialogs) |
| radius `input` | 12 dp (text fields) |
| radius `pill` | 50% / `CircleShape`-like (buttons, chips, FAB) |
| border `thick` | 3 dp — buttons, FAB, key tiles, dialogs, focused input, bottom-bar top line |
| border `thin` | 2 dp — cards, list rows, inputs, chips |
| spacing | `xs` 4 · `sm` 8 · `md` 12 · `lg` 16 · `xl` 24 dp |
| min touch target | 48 dp (Android standard; SkyTracker used 44 pt) |
| icon size | 24 dp; empty/error state icon 48 dp |
| shadow offset | 3 dp |

## The offset shadow

A hard shadow: the same shape, filled with `outline`, drawn **3 dp right and 3 dp down**, no blur. No Material elevation anywhere (`elevation = 0`, tonal elevation 0).

Implement once as a modifier in `ui/theme/OffsetShadow.kt`:

```kotlin
fun Modifier.offsetShadow(shape: Shape, color: Color, offset: Dp = 3.dp, enabled: Boolean = true) =
    if (!enabled) this else drawBehind {
        val o = offset.toPx()
        translate(o, o) { drawOutline(shape.createOutline(size, layoutDirection, this), color) }
    }
```

**Pressed state** (buttons, FAB): collect `interactionSource.collectIsPressedAsState()`; when pressed, drop the shadow and move the component `offset(3.dp, 3.dp)` onto where the shadow was — it looks physically pushed in. Use `indication = null` (no ripple) on these.

Shadow used on: buttons, FAB, stat tiles (`ReliabilityCard` figures, `RiskCard`), dialogs. **Not** on cards, list rows, inputs, chips.

## Shared components (look defined only here)

| Component | Look |
|---|---|
| `OpTijdButton(variant)` | Pill, `thick` outline, offset shadow + pressed behaviour, `button` text, min height 48 dp, horizontal padding 24 dp. Variants: **primary** `accentBlue`, **secondary** `card` (text colour `text`), **accent** `accentPink`, **danger** `accentRed`. Disabled: `card` fill, `textMuted` outline and text, no shadow. Loading: small spinner left of the text, presses blocked. |
| `OpTijdCard(highlighted)` | `card` fill, `thin` outline, radius 16, padding 16, 8 dp gap between children. `highlighted` = `accentPink` fill (Safest Departure) with `onAccent` text. No shadow. |
| `ListRow` / `RouteCard` / `DepartureRow` / `TripObservationRow` | Like a card but padding 12, row layout: optional leading icon · content column (title `bodyBold`, subtitle `caption` `textSecondary`) · trailing element (risk chip, delay, chevron). Pressed: fill turns `background`. Rows are separated by 8 dp gaps, not dividers. |
| `StatTile` | Label (`label`, `textSecondary`) · value (`display`/`heading`, Sansita) · optional hint (`caption`). `card` fill, `thick` outline, radius 16, **offset shadow**. `warning` variant = `accentYellow` fill, all text `onAccent`. Used in rows of 2–3 inside `ReliabilityCard` and for the final risk in `RiskCard`. |
| `OpTijdChip` (FilterChip, day chips, Log route filter) | Pill, `thin` outline, `background` fill, `label` text, height 48 dp, horizontal padding 16. Selected: `accentBlue` fill, `onAccent` text (no check-mark icon). Disabled: `textMuted` outline/text. |
| `RiskChip` | Pill, `thin` outline, band colour fill (see Risk colours), `label` text "23%". |
| `OpTijdTextField` | Label **above** the box (`label`, `text`); box `background` fill, `thin` outline, radius 12, padding 12; optional leading icon in `textSecondary`; clear "×" button when non-empty (search). Focused: outline becomes `thick` (keep size stable). Error: outline `negative` + error text below in `label` `negative`. Placeholder `textMuted`. Build on `BasicTextField` + `decorationBox`, or `OutlinedTextField` with these colours/shape. |
| `OpTijdSwitch` / `OpTijdSlider` | M3 components with colours from the theme: active track `accentBlue`, inactive track `card`, `outline` border; the Switch thumb is `onAccent` when on (a blue or light thumb would vanish on the blue track) and `outline` when off. The Slider gets a custom thumb (`accentBlue` circle, `thick` outline) and track (`thin` outline), because M3's track cannot have a border; dragging, steps and semantics remain M3's. |
| `OfflineBanner` | Full-width `accentYellow` strip, `thin` outline at the bottom, cloud-off icon + text in `onAccent`. |
| `StateView` (+ `ErrorView`, `LoadingView`) | Centered column: 48 dp icon (`textSecondary`), message (`body`, centred), optional button. Loading (`LoadingView`) = `CircularProgressIndicator` in `text` colour. Error (`ErrorView`) = alert/cloud-off icon + "Opnieuw proberen" primary button. Empty = `StateView` with topic icon + message (+ secondary button); this is the `EmptyState` of spec 04. |
| `ErrorText` | `label` style in `negative`, live region for accessibility. |
| `OpTijdConfirmDialog` | M3 `BasicAlertDialog` (alert dialog with custom content): `background` fill, `thick` outline, radius 16, padding 24, offset shadow, title `heading`, actions right-aligned in a row (secondary "Annuleren" + danger/primary action). Scrim = the platform dialog dim (≈ `overlay`); Compose dialogs have no scrim-colour setting. |
| `OpTijdIconButton` | Icon only, 48 dp touch target, icon in `text` colour, content description required. |

## Screen chrome

- **Screen container:** `background` fill, content padding 16 dp, 16 dp vertical gap between sections; content max width 600 dp centred (tablets).
- **Top bar:** `background` fill, no elevation/shadow, no divider; title in `heading` (Sansita); back arrow only (no text); actions as `IconButton`s.
- **Bottom bar:** `background` fill, a **3 dp `outline` line on top** (draw it as a border on top, not via elevation). Selected tab: **filled** icon, `text` colour, label `tabLabel`; unselected: **outlined** icon, `textSecondary`. M3 `NavigationBar` indicator pill in `accentBlue` (outline 2 dp) is allowed but optional — filled vs outlined icon is the required signal.
- **FAB:** pill/rounded, `accentBlue`, `thick` outline, offset shadow + pressed behaviour, icon + optional text ("+ Traject").
- **Icons:** Material Symbols via `androidx.compose.material:material-icons-extended`, Rounded style; filled for selected / outlined for unselected. Icons are decorative; the surrounding control carries the content description. (SkyTracker used Ionicons — same idea, Android-native set.)
- **Status bar / navigation bar:** edge-to-edge, icon colour follows the theme (dark icons in light theme).
- **App icon:** adaptive icon in the same style: pastel `accentBlue` background, black bold outlined foreground glyph (train/clock), monochrome layer for themed icons.

## Accessibility (kept from SkyTracker)

- Touch targets ≥ 48 dp; text scales with system font size; no clipped text.
- Colour is never the only signal (risk % text, "Veiligste keuze" label, ✓/✗ for missed transfer, filled vs outlined tab icon).
- Chips in a group are announced as selectable (`Modifier.selectable` / `Role.RadioButton` or `Role.Checkbox` for day chips) with selected state.
- WCAG AA contrast for text in both themes; re-check when changing a colour.

## Non-goals

- In-app theme switch, custom animations beyond the pressed offset, charts.
