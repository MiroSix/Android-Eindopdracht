package be.vives.optijd.data.repository

import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route
import java.time.Instant

/**
 * Live Journeys from iRail for a Route. They are never stored (ADR 0001).
 */
interface JourneyRepository {
    /** Fetches the next Journeys from now; throws on a network error. */
    suspend fun refresh(route: Route): List<Journey>

    /**
     * One page (at most 6) of Journeys departing from [from] on, also in the past, for the
     * background worker (spec 06). Throws on a network error.
     */
    suspend fun journeysFrom(route: Route, from: Instant): List<Journey>
}
