package be.vives.optijd.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Access to Routes. Every query also filters on userId, so an id of another user's Route
 * (e.g. a leftover id after switching accounts) never reads or changes that Route.
 * @Transaction is needed because the stations are loaded in extra queries.
 */
@Dao
interface RouteDao {
    @Transaction
    @Query("SELECT * FROM routes WHERE userId = :userId ORDER BY label")
    fun observeForUser(userId: String): Flow<List<RouteWithStations>>

    @Transaction
    @Query("SELECT * FROM routes WHERE id = :id AND userId = :userId")
    fun observeById(id: Long, userId: String): Flow<RouteWithStations?>

    /** One-shot read for the background worker. */
    @Transaction
    @Query("SELECT * FROM routes WHERE userId = :userId ORDER BY label")
    suspend fun getForUser(userId: String): List<RouteWithStations>

    /** Returns the generated id. */
    @Insert
    suspend fun insert(route: RouteEntity): Long

    /**
     * Saves the fields the user can edit, only if [route] belongs to route.userId.
     * Returns the number of updated rows (0 = not found for this user).
     */
    suspend fun updateDetails(route: RouteEntity): Int = updateEditableFields(
        id = route.id,
        userId = route.userId,
        label = route.label,
        fromStationId = route.fromStationId,
        toStationId = route.toStationId,
        transferStationId = route.transferStationId,
        travelDays = route.travelDays,
        windowStartMinute = route.windowStartMinute,
        windowEndMinute = route.windowEndMinute,
    )

    // lastLoggedDate is left out on purpose: it belongs to the worker, and an editor holding an
    // older copy of the Route must not undo it.
    @Query(
        """
        UPDATE routes SET label = :label, fromStationId = :fromStationId, toStationId = :toStationId,
            transferStationId = :transferStationId, travelDays = :travelDays,
            windowStartMinute = :windowStartMinute, windowEndMinute = :windowEndMinute
        WHERE id = :id AND userId = :userId
        """,
    )
    suspend fun updateEditableFields(
        id: Long,
        userId: String,
        label: String,
        fromStationId: String,
        toStationId: String,
        transferStationId: String?,
        travelDays: Int,
        windowStartMinute: Int,
        windowEndMinute: Int,
    ): Int

    /** Also deletes the Route's Trip Observations (foreign key CASCADE). Returns deleted rows. */
    @Query("DELETE FROM routes WHERE id = :id AND userId = :userId")
    suspend fun delete(id: Long, userId: String): Int

    @Query("UPDATE routes SET lastLoggedDate = :epochDay WHERE id = :id")
    suspend fun setLastLoggedDate(id: Long, epochDay: Long)
}
