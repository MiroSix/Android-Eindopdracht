package be.vives.optijd.fake

import be.vives.optijd.data.repository.JourneyRepository
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route
import java.io.IOException
import java.time.Instant

/**
 * In-memory [JourneyRepository]: [refresh] returns [journeys], or throws [error] when set.
 * [journeysFrom] pages through [journeys] like iRail: at most 6, departing from the given time on.
 */
class FakeJourneyRepository(var journeys: List<Journey> = emptyList()) : JourneyRepository {

    var error: IOException? = null

    /** [journeysFrom] throws for these Route ids (also when [error] is null). */
    val failingRouteIds = mutableSetOf<Long>()
    var refreshCount = 0
        private set

    /** Every `from` that [journeysFrom] was called with, in order. */
    val requestedFrom = mutableListOf<Instant>()
    private val last = mutableMapOf<Long, List<Journey>>()

    override suspend fun refresh(route: Route): List<Journey> {
        refreshCount++
        error?.let { throw it }
        last[route.id] = journeys
        return journeys
    }

    override fun lastJourneys(routeId: Long): List<Journey>? = last[routeId]

    override suspend fun journeysFrom(route: Route, from: Instant): List<Journey> {
        requestedFrom += from
        error?.let { throw it }
        if (route.id in failingRouteIds) throw IOException("fake failure for route ${route.id}")
        return journeys.filter { !it.scheduledDeparture.isBefore(from) }.sortedBy { it.scheduledDeparture }.take(6)
    }
}
