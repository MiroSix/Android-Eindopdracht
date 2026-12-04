package be.vives.optijd.data.repository

import be.vives.optijd.data.local.RouteDao
import be.vives.optijd.data.local.toDomain
import be.vives.optijd.data.local.toEntity
import be.vives.optijd.domain.model.Route
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** [RouteRepository] on top of Room. */
class RouteRepositoryImpl(private val routeDao: RouteDao) : RouteRepository {

    override fun observeRoutes(userId: String): Flow<List<Route>> =
        routeDao.observeForUser(userId).map { routes -> routes.map { it.toDomain() } }

    override fun observeRoute(userId: String, id: Long): Flow<Route?> =
        routeDao.observeById(id, userId).map { it?.toDomain() }

    override suspend fun getRoutes(userId: String): List<Route> =
        routeDao.getForUser(userId).map { it.toDomain() }

    override suspend fun save(userId: String, route: Route): Long {
        val entity = route.toEntity(userId)
        return if (route.id == 0L) {
            routeDao.insert(entity)
        } else {
            routeDao.updateDetails(entity)
            route.id
        }
    }

    override suspend fun delete(userId: String, routeId: Long) {
        routeDao.delete(routeId, userId)
    }

    override suspend fun setLastLoggedDate(routeId: Long, date: LocalDate) {
        routeDao.setLastLoggedDate(routeId, date.toEpochDay())
    }
}
