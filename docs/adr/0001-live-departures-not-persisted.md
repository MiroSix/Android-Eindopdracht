# Live departures are kept in memory, not in Room

The app is offline-first with Room as the single source of truth, except for live Journeys shown on Route Detail: they are fetched from iRail and held only in the ViewModel. Live delays and platforms become meaningless within minutes, so caching them would only show stale data as if it were current. When offline, Route Detail shows Reliability from Room and a "live data unavailable" notice instead of per-Departure Transfer Risk. Only Trip Observations (recorded after the fact) are persisted.
