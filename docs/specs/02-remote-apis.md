# 02 — Remote APIs

Two Retrofit instances (different base URLs), sharing one `OkHttpClient` and one `Moshi` (KSP codegen `@JsonClass(generateAdapter = true)` DTOs). Built in `AppContainer`. DTOs and Retrofit interfaces never leave `data/remote`; mappers convert them to domain models.

## iRail — `https://api.irail.be/`

Free, no key, max 3 requests/second. Docs: https://docs.irail.be

The old paths (`stations/`, `connections/`, `vehicle/`) answer with a `303` redirect to `v1/…`; the app calls the `v1/` paths directly so a call is one request, not two, against the rate limit.

- An OkHttp interceptor (`UserAgentInterceptor`) adds `User-Agent: OpTijd/1.0 (Android)` to every request of the shared client, iRail and Open-Meteo alike (generic, no personal data).
- A `RateLimitInterceptor` on the iRail client (`okHttpClient.newBuilder()`, so pool and threads stay shared) keeps ≥ 350 ms between iRail requests: the 3 requests/second limit holds even when screens and the worker call at the same time.
- Every call passes `format=json` and `lang=nl`.
- iRail returns numbers as **strings** (`"time": "1733300520"`, `"delay": "180"`). DTO fields are `String`; mappers convert: time = epoch **seconds**, delay = **seconds** → minutes (`/ 60`), `canceled` = `"0"`/`"1"`.

### `IRailApi`

```kotlin
@GET("v1/stations") suspend fun stations(@Query("format") f: String = "json", @Query("lang") l: String = "nl"): StationsDto
@GET("v1/connections") suspend fun connections(
    @Query("from") fromId: String, @Query("to") toId: String,
    @Query("date") date: String,          // ddMMyy
    @Query("time") time: String,          // HHmm
    @Query("timesel") timesel: String = "departure",
    @Query("results") results: Int = 6,
    @Query("format") f: String = "json", @Query("lang") l: String = "nl"): ConnectionsDto
// Not added: the spike in 06 showed /connections gives real delays for past times.
@GET("v1/vehicle") suspend fun vehicle(@Query("id") id: String, @Query("date") date: String,
    @Query("format") f: String = "json", @Query("lang") l: String = "nl"): VehicleDto
```

### Relevant response fields

- `/stations` → `station[]`: `id`, `name`, `locationX` (lon), `locationY` (lat).
- `/connections` → `connection[]`:
  - `departure`: `station`, `stationinfo.id`, `time`, `delay`, `platform`, `canceled`, `vehicle` (e.g. `BE.NMBS.IC1832`), `vehicleinfo.shortname` (e.g. `IC 1832`)
  - `arrival`: same fields at destination
  - `vias.via[]` (absent for direct Journeys): `stationinfo.id`, `arrival{time, delay, canceled, vehicle}`, `departure{time, delay, platform, canceled, vehicleinfo.shortname}`
- `/vehicle` → `stops.stop[]`: `stationinfo.id`, `scheduledArrivalTime`, `arrivalDelay`, `scheduledDepartureTime`, `departureDelay`, `departureCanceled`. **Only used as fallback** (see 06).

### Mapping a connection to a `Journey`

- Direct Route: keep only connections **without** vias (absent or empty `vias`).
- Transfer Route: keep only connections with **exactly one** via whose `stationinfo.id == route.transfer.id`.
- `vehicleId` = `departure.vehicleinfo.shortname` without spaces (`IC1832`); `connectingVehicleId` = via `departure.vehicleinfo.shortname` the same way.
- `platform`: `""` or `"?"` (not known yet) becomes null. Delays are rounded down to whole minutes (90 s → 1).
- A connection with an unparsable `time` or without `vehicleinfo`/`stationinfo` is skipped (those DTO fields are nullable), so one odd entry never breaks the whole list.
- `arrivalDelay` = via `arrival.delay` (transfer) or `arrival.delay` (direct).
- `connectingDepartureDelay` = via `departure.delay`; `transferTime` = (via departure time − via arrival time) in minutes.
- `cancelled` = first train cancelled; `connectingCancelled` = via departure cancelled.

### Live Journeys for Route Detail

`JourneyRepository.refresh(route)` calls `/connections` with date/time = now, `results = 6`, maps and returns the list. Nothing is stored: the list lives only in the Route Detail ViewModel (ADR 0001), so a request that throws leaves the list on screen untouched.

`JourneyRepository.journeysFrom(route, from: Instant)` does the same request and mapping for any time (also in the past), without storing the result. The background worker uses it (06).

## Open-Meteo — `https://api.open-meteo.com/`

Free for non-commercial use, no key. Docs: https://open-meteo.com/en/docs

```kotlin
@GET("v1/forecast") suspend fun forecast(
    @Query("latitude") lat: Double, @Query("longitude") lon: Double,
    @Query("hourly") hourly: String = "temperature_2m,precipitation,wind_gusts_10m",
    @Query("timezone") tz: String = "Europe/Brussels",
    @Query("timeformat") tf: String = "unixtime",
    @Query("past_days") pastDays: Int = 1,
    @Query("forecast_days") forecastDays: Int = 2): ForecastDto
```

Response: `hourly.time[]` (unix seconds), `hourly.temperature_2m[]` (°C), `hourly.precipitation[]` (mm), `hourly.wind_gusts_10m[]` (km/h) — parallel arrays, mapped to `List<HourlyWeather>`. Open-Meteo sends `null` for a missing value, so the three weather fields of `HourlyWeather` are nullable.

Open-Meteo reports `precipitation` (sum) and `wind_gusts_10m` (max) over the hour **before** each timestamp, so the mapper sets `HourlyWeather.time` = timestamp − 1 h: an `HourlyWeather` describes `[time, time + 1 h)`.

`WeatherRepository.weatherAt(station, instant)` returns the `HourlyWeather` of the hour containing `instant` (truncate to hour), or null. Results are cached in memory per (station id, today's date in Europe/Brussels): one response covers yesterday, today and tomorrow, so this costs one call per Station per day.

## Connectivity

`ConnectivityObserver` (in `data/network`) wraps `ConnectivityManager.registerDefaultNetworkCallback` in a `callbackFlow<Boolean>` (`NET_CAPABILITY_INTERNET` + `VALIDATED`), `distinctUntilChanged()`, initial value from `activeNetwork`. Exposed via `AppContainer` as `isOnline: Flow<Boolean>`; ViewModels take that `Flow<Boolean>`, so tests pass a `MutableStateFlow<Boolean>` (no fake class needed).

- `OfflineBanner` composable (Dutch text: "Geen internetverbinding – je ziet lokaal opgeslagen gegevens") is shown on top of Route Detail, Route Editor (when station cache is empty) and the Log when offline.
- ViewModels do not call the network while offline; they show cached data.
- Requires `ACCESS_NETWORK_STATE` and `INTERNET` permissions.

## Non-goals

- `/liveboard` and `/disturbances` endpoints.
- Retry/backoff beyond what WorkManager provides.
- Disk HTTP cache.

## Acceptance criteria

- MockWebServer tests verify: string → number mapping, delay seconds → minutes, direct vs transfer filtering, the via at the wrong station is rejected, `User-Agent` header present.
- With airplane mode on, the app shows the offline banner within a second and keeps showing Routes, Log and Reliability.
