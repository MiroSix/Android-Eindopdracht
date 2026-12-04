package be.vives.optijd.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Access to Trip Observations. They belong to a user through their Route, so every query joins
 * routes and filters on userId.
 */
@Dao
interface TripObservationDao {
    /** The Log: observations of [userId]'s Routes, newest first; [routeId] null = all Routes. */
    @Query(
        """
        SELECT trip_observations.* FROM trip_observations
        INNER JOIN routes ON routes.id = trip_observations.routeId
        WHERE routes.userId = :userId AND (:routeId IS NULL OR trip_observations.routeId = :routeId)
        ORDER BY trip_observations.scheduledDeparture DESC
        """,
    )
    fun observeForUser(userId: String, routeId: Long?): Flow<List<TripObservationEntity>>

    @Query(
        """
        SELECT trip_observations.* FROM trip_observations
        INNER JOIN routes ON routes.id = trip_observations.routeId
        WHERE trip_observations.routeId = :routeId AND routes.userId = :userId
        ORDER BY trip_observations.scheduledDeparture DESC
        """,
    )
    fun observeForRoute(routeId: Long, userId: String): Flow<List<TripObservationEntity>>

    @Query(
        """
        SELECT trip_observations.* FROM trip_observations
        INNER JOIN routes ON routes.id = trip_observations.routeId
        WHERE trip_observations.routeId = :routeId AND routes.userId = :userId
        ORDER BY trip_observations.scheduledDeparture DESC
        """,
    )
    suspend fun getForRoute(routeId: Long, userId: String): List<TripObservationEntity>

    @Query(
        """
        SELECT trip_observations.* FROM trip_observations
        INNER JOIN routes ON routes.id = trip_observations.routeId
        WHERE trip_observations.id = :id AND routes.userId = :userId
        """,
    )
    suspend fun getById(id: Long, userId: String): TripObservationEntity?

    /**
     * Editor: adds a new observation and returns its id. Throws SQLiteConstraintException when the
     * Route already has an observation of the same Train and departure (unique index).
     */
    @Insert
    suspend fun insert(observation: TripObservationEntity): Long

    /** Editor: saves changes; throws SQLiteConstraintException on a unique-index collision. */
    @Update
    suspend fun update(observation: TripObservationEntity)

    /**
     * Worker: adds observations and skips those whose (routeId, vehicleId, scheduledDeparture)
     * already exists, so a rerun makes no duplicates and never overwrites a manual or edited row.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(observations: List<TripObservationEntity>)

    /** Returns the number of deleted rows (0 = not found for this user). */
    @Query(
        """
        DELETE FROM trip_observations
        WHERE id = :id AND routeId IN (SELECT id FROM routes WHERE userId = :userId)
        """,
    )
    suspend fun delete(id: Long, userId: String): Int
}
