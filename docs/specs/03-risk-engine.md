# 03 — Risk engine (domain layer)

All classes in `domain/risk` and `domain/usecase` are pure Kotlin, take their inputs as parameters, and receive "now" via a `Clock`. This is the complexity requirement of the exam: three data sources (Room history, live iRail, Open-Meteo weather) combined in four steps.

## Notation

| Symbol | Meaning |
|---|---|
| `S` | transfer time of the **Journey being evaluated** (minutes) |
| `m` | minimum transfer time: the fixed constant `MIN_TRANSFER_MINUTES` = 2 (`domain/model`; not a setting) |
| `margin` | `S − m` |
| `d1` | `arrivalDelay` of an observation (first train at transfer station) |
| `d2` | `connectingDepartureDelay` of an observation |
| `MIN_SAMPLES` | 5 |
| `LATE_THRESHOLD` | 6 minutes |

**Missed (for a historical observation, against the current margin, with weather shift `Δ`):**
`missed = cancelled || (d1 + Δ − d2 > margin)`

Observations of a transfer Route with null `d2` are ignored, except cancelled ones: a cancelled train is a Missed Transfer whatever the delays (`missed` does not need `d2` then).

**Recency weight:** `w = 0.5^(ageDays / HALF_LIFE_DAYS)`, `HALF_LIFE_DAYS = 30`, `ageDays` = days between observation's `scheduledDeparture` and now (fractional, at least 0 so a mistyped future date never weighs more than a new observation). The half-life is a constructor parameter (tests use `Double.POSITIVE_INFINITY` → all weights 1).

**Smoothed probability:** `P = (Σ w·missed + 1) / (Σ w + 2)`.

**Hour slot:** observations of the same Route whose `scheduledDeparture` (Europe/Brussels) is in the same clock hour as the evaluated Journey's departure (07:42 → 07:00–07:59), any day.

A step with fewer than `MIN_SAMPLES` observations (raw count) is **skipped**; the result records why.

## Result types

```kotlin
// probability null = skipped; skipReason then says why
data class StepResult(val probability: Double?, val sampleSize: Int, val skipReason: SkipReason? = null)
enum class SkipReason { TOO_LITTLE_DATA, NO_BAD_WEATHER_FORECAST, NO_WEATHER_DATA }

data class RiskBreakdown(
    val basic: StepResult, val margin: Int,                                       // step 1
    val weather: StepResult, val weatherCategory: WeatherCategory?, val weatherDelta: Double,  // step 2
    val live: StepResult, val alpha: Double,                                      // step 3
    val chronic: StepResult, val routeLateShare: Double, val c: Double,           // step 4
    val finalRisk: Double?          // null when step 1 was skipped
)
data class DepartureRisk(val journey: Journey, val breakdown: RiskBreakdown?)  // breakdown null for Direct Route
```

The extra fields of `RiskBreakdown` are the numbers the risk breakdown dialog on Route Detail explains each step with (one flat class, no per-step detail types).

`StepResult.probability` is the step's **own** number: step 1 and 2 `P` of the slot (step 2 with the shift), step 3 `P_live`, step 4 `pTrain`. The combination happens only in `finalRisk`. Every live Journey has a departure delay, so step 3 has no "no live data" case.

`WeatherImpactCalculator`, `ChronicLatenessCalculator` and `ReliabilityCalculator` hold no state, so they are Kotlin `object`s. `TransferRiskCalculator` is a class because its half-life is a constructor parameter (tests pass `∞` so every observation weighs 1); `LiveDelayEstimator` reuses it.

## Step 1 — `TransferRiskCalculator`

`fun basicRisk(slotObservations, margin, shift = 0.0, now): StepResult`

Smoothed weighted probability of `missed` over the hour slot. Skipped if < 5 observations.

## Step 2 — `WeatherImpactCalculator`

Categories (from an `HourlyWeather`):

| Category | Condition |
|---|---|
| `RAIN` | precipitation ≥ 0.5 mm/h |
| `WIND` | wind gusts ≥ 50 km/h |
| `FROST` | temperature ≤ 0 °C |

"Good weather" = none of the categories.

`fun deltaFor(category, routeObservations): Double` — over **all** observations of the Route that have weather data (at least one of the three weather values; a missing value never makes a category):
`Δ = mean(d1 | category) − mean(d1 | good weather)`, clamped to ≥ 0. Returns 0 if either group has < 5 observations.

`fun weatherShift(forecast: HourlyWeather?, routeObservations): Pair<WeatherCategory?, Double>` — the forecast's categories, take the **largest** Δ (not the sum).

`fun sampleSize(category, routeObservations): Int` — the smaller of the two groups; Δ needs it ≥ 5. The use case uses it to tell "too little data" apart from "bad weather made no difference" (Δ clamped to 0 with enough data → applied with Δ = 0).

Step 2 result:
- forecast null → skipped (`NO_WEATHER_DATA`), P_hist = step 1
- no bad-weather category forecast → skipped (`NO_BAD_WEATHER_FORECAST`), P_hist = step 1
- bad weather but every forecast category has `sampleSize` < 5 → skipped (`TOO_LITTLE_DATA`, largest sampleSize), P_hist = step 1
- otherwise `basicRisk(slotObservations, margin, shift = Δ)`; P_hist = this value

## Step 3 — `LiveDelayEstimator`

Input: Journey's live `departureDelay`, minutes `t` from now until the **scheduled** departure, all observations of the Route.

- Similar = observations with `|departureDelay − liveDelay| ≤ 1`. Fewer than 5 → skipped (`TOO_LITTLE_DATA`), `α = 0`.
- `P_live` = smoothed weighted probability of `missed` (no weather shift) over the similar observations.
- `α = 0.8 − 0.6 · clamp(t / 60, 0, 1)` → 0.8 at departure, 0.2 at ≥ 60 min.

## Step 4 — `ChronicLatenessCalculator`

"Late" = `cancelled || d1 ≥ 6`.

- Train history = last 20 observations of this Route with the same `vehicleId` (by `scheduledDeparture` desc). Fewer than 5 → skipped, `c = 0`.
- `pTrain` = share late in train history; `pRoute` = share late over all observations of the Route (unweighted).
- `c = clamp((pTrain − pRoute) / pRoute, 0, 0.5)`; if `pRoute == 0`: `c = 0.5` when `pTrain > 0`, else 0.

## Result — `GetSafestDepartureUseCase`

```kotlin
class GetSafestDepartureUseCase(transferRisk: TransferRiskCalculator, live: LiveDelayEstimator, clock: Clock) {
    operator fun invoke(route: Route, journeys: List<Journey>, observations: List<TripObservation>,
                        forecast: (Journey) -> HourlyWeather?, m: Int): SafestDepartureResult
}
data class SafestDepartureResult(val risks: List<DepartureRisk>, val safest: DepartureRisk?)
```

The use case receives already-loaded data (the ViewModel collects it from repositories); it does no I/O itself.

Per Journey:
1. Direct Route → `breakdown = null` (no risk).
2. Journey or connecting train cancelled → `finalRisk = 1.0`, never safest.
3. Step 1 skipped → `finalRisk = null` ("te weinig gegevens").
4. Otherwise `finalRisk = min(1.0, ((1 − α)·P_hist + α·P_live) · (1 + c))`, with `P_live` = 0 when α = 0.

**Safest Departure** = Journey with the lowest non-null `finalRisk`; ties → earliest departure. Null when no Journey has a risk.

## `ReliabilityCalculator`

`fun calculate(observations): Reliability?` over all observations of a Route, unweighted, excluding cancelled for the delay stats:

- `onTimeShare` = share of observations with `!cancelled && d1 < 6`
- `averageDelay` = mean `d1` of non-cancelled
- `p90Delay` = 90th percentile of `d1` of non-cancelled (nearest-rank: sorted, index `ceil(0.9·n) − 1`)
- `cancelledShare`, `sampleSize`
- Returns null if fewer than 5 observations.

Works for Direct and transfer Routes.

## Risk bands (UI)

| Band | Risk | Colour |
|---|---|---|
| Low | < 20% | `accentGreen` |
| Medium | 20–50% | `accentYellow` |
| High | > 50% | `accentRed` |

`RiskBand.of(risk: Double)` lives in the domain layer; colours in `ui/theme` (see 08).

## Worked example (must be a unit test)

Brugge → Antwerpen-Centraal via Gent-Sint-Pieters, train IC 1832 at 07:42. `S = 6`, `m = 2` → margin 4. Now 07:12, rain 2.4 mm/h forecast. Half-life = ∞.

| Step | Data | Expected |
|---|---|---|
| 1 | 24 observations in slot 07:00–07:59, 5 with `d1 − d2 > 4` | (5+1)/(24+2) = **23.1%** |
| 2 | Δ_rain = 1.8 min from history; with shift, 8 of 24 beyond margin | (8+1)/(24+2) = **34.6%** |
| 3 | live delay +3, t = 30 → α = 0.5; 9 similar, 4 missed → (4+1)/(9+2) = 45.5%; mix 0.5·34.6 + 0.5·45.5 | **40.0%** |
| 4 | IC 1832 late in 55% of last 20, route 25% → c = min(0.5, 1.2) = 0.5; 40.0 × 1.5 | **60.0%** |

A second Journey at 07:12 with ~6% risk must be returned as the Safest Departure. Assert with tolerance 0.5 percentage point.

## Non-goals

- Machine learning, regression models, configurable weights in the UI.
- Using weather in the live step or the chronic step.
