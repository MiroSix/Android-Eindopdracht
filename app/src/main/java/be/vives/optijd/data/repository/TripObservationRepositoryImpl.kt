package be.vives.optijd.data.repository

import android.database.sqlite.SQLiteConstraintException
import be.vives.optijd.data.local.TripObservationDao
import be.vives.optijd.data.local.toDomain
import be.vives.optijd.data.local.toEntity
import be.vives.optijd.domain.model.TripObservation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** [TripObservationRepository] on top of Room. */
class TripObservationRepositoryImpl(private val dao: TripObservationDao) : TripObservationRepository {

    override fun observeForUser(userId: String, routeId: Long?): Flow<List<TripObservation>> =
        dao.observeForUser(userId, routeId).map { list -> list.map { it.toDomain() } }

    override fun observeForRoute(userId: String, routeId: Long): Flow<List<TripObservation>> =
        dao.observeForRoute(routeId, userId).map { list -> list.map { it.toDomain() } }

    override suspend fun getForRoute(userId: String, routeId: Long): List<TripObservation> =
        dao.getForRoute(routeId, userId).map { it.toDomain() }

    override suspend fun getById(userId: String, id: Long): TripObservation? =
        dao.getById(id, userId)?.toDomain()

    override suspend fun save(observation: TripObservation): Boolean {
        val entity = observation.toEntity()
        return try {
            if (observation.id == 0L) dao.insert(entity) else dao.update(entity)
            true
        } catch (e: SQLiteConstraintException) {
            // Unique index (routeId, vehicleId, scheduledDeparture): this Journey is already logged.
            false
        }
    }

    override suspend fun insertAll(observations: List<TripObservation>) =
        dao.insertAll(observations.map { it.toEntity() })

    override suspend fun delete(userId: String, id: Long) {
        dao.delete(id, userId)
    }
}
