# 06 — Background logging

Builds the history the risk engine needs by recording a Trip Observation for **every** Journey in each Route's Departure Window ([ADR 0002](../adr/0002-observe-every-journey-in-window.md)).

## Scheduling — `WorkScheduler`

- `TripLoggingWorker` is a `CoroutineWorker`, enqueued as unique periodic work `"trip_logging"`, every **1 hour**, constraint `NetworkType.CONNECTED`, policy `ExistingPeriodicWorkPolicy.KEEP`.
- Enqueued when a user is logged in **and** `auto_logging_enabled` is true (checked in `OpTijdApplication` and whenever either changes).
- Cancelled on sign-out or when the setting is switched off.
- The worker gets its dependencies from `(applicationContext as OpTijdApplication).container` (no custom WorkerFactory needed).

## Algorithm — `RecordTripObservationsUseCase` (called by the worker)

For the logged-in user (no user → `Result.success()` and stop):

1. For each Route, for each date `d` in {yesterday, today}:
   - `d` is a travel day of the Route,
   - `d > lastLoggedDate` (or never logged),
   - `windowEnd(d) + 2 h ≤ now` (all trains have arrived).
2. Fetch Journeys: `/connections` from `windowStart(d)`, `results = 6`. If the last Journey still departs before `windowEnd`, request again from that Journey's departure + 1 min. Stop when past the window or after 5 requests. Keep Journeys departing within `[windowStart, windowEnd]`.
3. Fetch weather once per Route and date at the departure station (`past_days = 1`) and take the hour of each Journey's departure.
4. Map each Journey to a `TripObservation` (`isManual = false`, `missedTransfer` computed with current `m`) and `insertAll` (unique key + IGNORE: no duplicates, and an existing manual or edited observation is kept).
5. Set `lastLoggedDate = d`.

- iRail calls are sequential with a `delay(400)` between them (≤ 3 req/s).
- A failure for one Route is logged and skipped (that date is retried next run because `lastLoggedDate` is not updated). Network errors for all Routes → `Result.retry()`.

## Verification spike (do first)

Before building the worker, verify manually that `/connections` with a past date/time (earlier today and yesterday) returns **real delays**. If it does not:

- **Fallback:** use `/connections` only to find the train numbers and scheduled times, then call `/vehicle?id=…&date=…` per train and read the delays at the departure / transfer / destination stops. Record the outcome of the spike in this spec.

## Non-goals

- Exact-time scheduling (AlarmManager), foreground service, notifications.
- Logging more than one day back.

## Acceptance criteria

- With a Route 07:00–09:00 on today's weekday, after 11:00 a worker run creates one observation per Journey in the window and a second run creates no duplicates.
- Turning auto-logging off cancels the work (visible in App Inspection → Background Task Inspector).
- Use case tested with fake repositories: window filtering, travel-day check, dedupe, `lastLoggedDate` update, failure keeps `lastLoggedDate`.
