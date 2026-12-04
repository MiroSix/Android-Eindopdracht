package be.vives.optijd.fake

import be.vives.optijd.data.repository.RouteRepository
import be.vives.optijd.domain.model.Route
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** In-memory [RouteRepository]: Routes are kept per user id, like the real user scoping. */
class FakeRouteRepository : RouteRepository {

    /** Route id → (owner, Route). */
    private val routes = MutableStateFlow<Map<Long, Pair<String, Route>>>(emptyMap())
    private var nextId = 1L

    /** Adds [route] for [userId] directly and returns it with its id. */
    fun add(userId: String, route: Route): Route {
        val id = if (route.id == 0L) nextId++ else route.id
        val saved = route.copy(id = id)
        routes.value += id to (userId to saved)
        return saved
    }

    override fun observeRoutes(userId: String): Flow<List<Route>> =
        routes.map { all -> all.values.filter { it.first == userId }.map { it.second } }

    override fun observeRoute(userId: String, id: Long): Flow<Route?> =
        routes.map { all -> all[id]?.takeIf { it.first == userId }?.second }

    override suspend fun getRoutes(userId: String): List<Route> =
        routes.value.values.filter { it.first == userId }.map { it.second }

    override suspend fun save(userId: String, route: Route): Long = add(userId, route).id

    override suspend fun delete(userId: String, routeId: Long) {
        if (routes.value[routeId]?.first == userId) routes.value -= routeId
    }

    override suspend fun setLastLoggedDate(routeId: Long, date: LocalDate) {
        val (owner, route) = routes.value[routeId] ?: return
        routes.value += routeId to (owner to route.copy(lastLoggedDate = date))
    }
}
