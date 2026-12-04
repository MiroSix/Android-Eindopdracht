package be.vives.optijd.fake

import be.vives.optijd.data.repository.JourneyRepository
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route
import java.io.IOException

/** In-memory [JourneyRepository]: [refresh] returns [journeys], or throws [error] when set. */
class FakeJourneyRepository(var journeys: List<Journey> = emptyList()) : JourneyRepository {

    var error: IOException? = null
    var refreshCount = 0
        private set
    private val last = mutableMapOf<Long, List<Journey>>()

    override suspend fun refresh(route: Route): List<Journey> {
        refreshCount++
        error?.let { throw it }
        last[route.id] = journeys
        return journeys
    }

    override fun lastJourneys(routeId: Long): List<Journey>? = last[routeId]
}
