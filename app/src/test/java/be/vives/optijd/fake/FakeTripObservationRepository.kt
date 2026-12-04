package be.vives.optijd.fake

import be.vives.optijd.data.repository.TripObservationRepository
import be.vives.optijd.domain.model.TripObservation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory [TripObservationRepository]. Observations are scoped to a user through the Routes in
 * [routes], like the real join on `routes.userId`. Keeps the unique key (route, train, departure).
 */
class FakeTripObservationRepository(private val routes: FakeRouteRepository) : TripObservationRepository {

    private val observations = MutableStateFlow<Map<Long, TripObservation>>(emptyMap())
    private var nextId = 1L

    /** Adds [observation] directly (no duplicate check) and returns it with its id. */
    fun add(observation: TripObservation): TripObservation {
        val saved = observation.copy(id = if (observation.id == 0L) nextId++ else observation.id)
        observations.value += saved.id to saved
        return saved
    }

    val all: List<TripObservation> get() = observations.value.values.toList()

    override fun observeForUser(userId: String, routeId: Long?): Flow<List<TripObservation>> =
        observations.map { all ->
            val owned = routes.getRoutes(userId).map { it.id }.toSet()
            all.values
                .filter { it.routeId in owned && (routeId == null || it.routeId == routeId) }
                .sortedByDescending { it.scheduledDeparture }
        }

    override fun observeForRoute(userId: String, routeId: Long): Flow<List<TripObservation>> =
        observeForUser(userId, routeId)

    override suspend fun getForRoute(userId: String, routeId: Long): List<TripObservation> =
        observations.value.values.filter { it.routeId == routeId && owns(userId, it) }

    override suspend fun getById(userId: String, id: Long): TripObservation? =
        observations.value[id]?.takeIf { owns(userId, it) }

    override suspend fun save(observation: TripObservation): Boolean {
        val duplicate = observations.value.values.any {
            it.id != observation.id && it.routeId == observation.routeId &&
                it.vehicleId == observation.vehicleId && it.scheduledDeparture == observation.scheduledDeparture
        }
        if (duplicate) return false
        add(observation)
        return true
    }

    override suspend fun insertAll(observations: List<TripObservation>) {
        observations.forEach { save(it) }
    }

    override suspend fun delete(userId: String, id: Long) {
        if (getById(userId, id) != null) observations.value -= id
    }

    private suspend fun owns(userId: String, observation: TripObservation) =
        routes.getRoutes(userId).any { it.id == observation.routeId }
}
