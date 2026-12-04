package be.vives.optijd.data.repository

import be.vives.optijd.domain.model.Route
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * CRUD for the Routes of a user. The caller passes the Firebase uid (from AuthRepository);
 * every read and write is limited to that user's Routes.
 */
interface RouteRepository {
    fun observeRoutes(userId: String): Flow<List<Route>>

    /** Null when the Route does not exist or belongs to another user. */
    fun observeRoute(userId: String, id: Long): Flow<Route?>

    /** One-shot read for the background worker. */
    suspend fun getRoutes(userId: String): List<Route>

    /**
     * Inserts a new Route (id 0) or updates the user-editable fields of an existing one
     * (lastLoggedDate is kept). Returns the Route's id.
     */
    suspend fun save(userId: String, route: Route): Long

    /** Also deletes the Route's Trip Observations. */
    suspend fun delete(userId: String, routeId: Long)

    suspend fun setLastLoggedDate(routeId: Long, date: LocalDate)
}
