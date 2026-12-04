package be.vives.optijd.data.repository

import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route

/**
 * Live Journeys from iRail for a Route. The last result per Route is kept in memory only
 * (ADR 0001), so Insights can reuse what Route Detail loaded.
 */
interface JourneyRepository {
    /** Fetches the next Journeys from now and remembers them; throws on a network error. */
    suspend fun refresh(route: Route): List<Journey>

    /** The last successfully fetched Journeys of [routeId], or null if none were fetched yet. */
    fun lastJourneys(routeId: Long): List<Journey>?
}
