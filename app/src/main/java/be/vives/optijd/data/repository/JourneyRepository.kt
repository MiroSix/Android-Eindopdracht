package be.vives.optijd.data.repository

import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route
import java.time.Instant

/**
 * Live Journeys from iRail for a Route. The last result per Route is kept in memory only
 * (ADR 0001), so Insights can reuse what Route Detail loaded.
 */
interface JourneyRepository {
    /** Fetches the next Journeys from now and remembers them; throws on a network error. */
    suspend fun refresh(route: Route): List<Journey>

    /** The last successfully fetched Journeys of [routeId], or null if none were fetched yet. */
    fun lastJourneys(routeId: Long): List<Journey>?

    /**
     * One page (at most 6) of Journeys departing from [from] on, also in the past, for the
     * background worker (spec 06). Not remembered; throws on a network error.
     */
    suspend fun journeysFrom(route: Route, from: Instant): List<Journey>
}
