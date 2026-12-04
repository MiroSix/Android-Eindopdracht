# 01 — Data model

## Room database

`OpTijdDatabase` (version 1, `exportSchema = true`), three tables.

```
Station 1 ──< Route (from, to, transfer?)      Route 1 ──< TripObservation (cascade delete)
```

### `stations` — `StationEntity`

| Column | Type | Notes |
|---|---|---|
| `id` | `String` PK | iRail id, e.g. `BE.NMBS.008891009` |
| `name` | `String` | Dutch name (`lang=nl`) |
| `lat` | `Double` | iRail `locationY` |
| `lon` | `Double` | iRail `locationX` |

Shared by all users. Filled from iRail `/stations` (see 02).

### `routes` — `RouteEntity`

| Column | Type | Notes |
|---|---|---|
| `id` | `Long` PK autoGenerate | |
| `userId` | `String` | Firebase uid; index |
| `fromStationId` | `String` FK → stations.id | index, `onDelete = RESTRICT` |
| `toStationId` | `String` FK → stations.id | index, `onDelete = RESTRICT` |
| `transferStationId` | `String?` FK → stations.id | index, `RESTRICT`; null = Direct Route |
| `label` | `String` | e.g. "Naar het werk" |
| `travelDays` | `Int` | bitmask, bit 0 = Monday … bit 6 = Sunday |
| `windowStartMinute` | `Int` | minutes since midnight, 0–1439 |
| `windowEndMinute` | `Int` | minutes since midnight, > start, max 180 min after start |
| `lastLoggedDate` | `Long?` | epoch day of the last day the worker logged; null = never |

### `trip_observations` — `TripObservationEntity`

| Column | Type | Notes |
|---|---|---|
| `id` | `Long` PK autoGenerate | |
| `routeId` | `Long` FK → routes.id | index, `onDelete = CASCADE` |
| `vehicleId` | `String` | Train, e.g. `IC1832` (iRail short name) |
| `scheduledDeparture` | `Long` | epoch millis, first train at departure station |
| `departureDelay` | `Int` | minutes, first train at departure station (live-correction input) |
| `arrivalDelay` | `Int` | minutes, first train at the transfer station — or at the destination for a Direct Route (`d1`) |
| `connectingDepartureDelay` | `Int?` | minutes, second train at the transfer station (`d2`); null for Direct Route |
| `transferTime` | `Int?` | minutes, scheduled time between arrival and connecting departure (`S`); null for Direct Route |
| `missedTransfer` | `Boolean` | computed at save time (see below); always false for Direct Route |
| `cancelled` | `Boolean` | either train cancelled |
| `platform` | `String?` | departure platform |
| `temperature` | `Double?` | °C at departure hour |
| `precipitation` | `Double?` | mm/h at departure hour |
| `windGusts` | `Double?` | km/h at departure hour |
| `recordedAt` | `Long` | epoch millis when saved |
| `isManual` | `Boolean` | true if entered via the editor |

Unique index on `(routeId, vehicleId, scheduledDeparture)`; worker inserts with `OnConflictStrategy.REPLACE` semantics via `@Upsert`.

**`missedTransfer` at save time** = `cancelled || (arrivalDelay − connectingDepartureDelay > transferTime − m)` with the current setting `m`. It is shown in the Log only; the risk engine always re-evaluates against the current margin (see 03).

### DAOs

`StationDao`
- `suspend fun upsertAll(stations: List<StationEntity>)`
- `fun search(query: String): Flow<List<StationEntity>>` — `name LIKE '%' || :query || '%' ORDER BY name LIMIT 50`
- `suspend fun getById(id: String): StationEntity?`
- `suspend fun count(): Int`

`RouteDao`
- `fun observeForUser(userId: String): Flow<List<RouteWithStations>>` (`@Transaction`, `@Relation` to the 3 stations)
- `fun observeById(id: Long): Flow<RouteWithStations?>`
- `suspend fun getForUser(userId: String): List<RouteWithStations>` (worker)
- `suspend fun insert(route: RouteEntity): Long`, `update`, `delete`
- `suspend fun setLastLoggedDate(id: Long, epochDay: Long)`

`TripObservationDao`
- `fun observeForUser(userId: String, routeId: Long?): Flow<List<TripObservationWithRoute>>` — join routes on userId; `routeId` null = all; ordered by `scheduledDeparture DESC`
- `fun observeForRoute(routeId: Long): Flow<List<TripObservationEntity>>`
- `suspend fun getForRoute(routeId: Long): List<TripObservationEntity>`
- `suspend fun getById(id: Long): TripObservationEntity?`
- `suspend fun upsert(o: TripObservationEntity)`, `suspend fun upsertAll(list)`, `suspend fun delete(o)`

All writes are `suspend`, all reads for UI are `Flow`.

## Domain models (`domain/model`)

Plain Kotlin data classes; mappers `toDomain()` / `toEntity()` live in `data/local`.

- `Station(id, name, lat, lon)`
- `Route(id, label, from: Station, to: Station, transfer: Station?, travelDays: Set<DayOfWeek>, windowStart: LocalTime, windowEnd: LocalTime)` with `val isDirect get() = transfer == null`
- `TripObservation(...)` mirroring the entity with `Instant` / `Int` minutes
- `Journey` — live, not persisted: `vehicleId`, `scheduledDeparture: Instant`, `departureDelay`, `platform`, `cancelled`, and for transfer Journeys `arrivalAtTransfer: Instant`, `arrivalDelay`, `connectingVehicleId`, `connectingDeparture: Instant`, `connectingDepartureDelay`, `connectingCancelled`; derived `transferTime` (minutes between scheduled arrival and connecting departure)
- `HourlyWeather(time: Instant, temperature, precipitation, windGusts)`

## Settings (DataStore Preferences)

`SettingsRepository`

| Key | Type | Default |
|---|---|---|
| `min_transfer_minutes` (`m`) | Int | 2 (range 0–10) |
| `auto_logging_enabled` | Boolean | true |
| `stations_fetched_at` | Long | 0 (epoch millis) |

Exposes `val settings: Flow<Settings>` and `suspend fun setMinTransfer(..)`, `setAutoLogging(..)`, `setStationsFetchedAt(..)`.

## Repositories (data layer, interface + Impl)

| Repository | Responsibility |
|---|---|
| `StationRepository` | `search(query)`, `ensureStationsCached()` — fetch `/stations` when table empty or `stations_fetched_at` older than 30 days |
| `RouteRepository` | CRUD + observe Routes for the current user |
| `TripObservationRepository` | CRUD + observe Trip Observations; `getForRoute` for calculations |
| `JourneyRepository` | live Journeys from iRail for a Route; keeps the last result per routeId in memory (`Map`) so Insights can reuse it |
| `WeatherRepository` | hourly forecast / past weather from Open-Meteo for a coordinate |
| `SettingsRepository` | see above |
| `AuthRepository` | see 05 |

## Acceptance criteria

- Deleting a Route deletes its Trip Observations (cascade); deleting a Station referenced by a Route is impossible.
- Inserting the same (route, train, scheduled departure) twice results in one row.
- Routes and Trip Observations of user A are never returned while user B is logged in.
- Instrumented DAO tests cover the above (see 07).
