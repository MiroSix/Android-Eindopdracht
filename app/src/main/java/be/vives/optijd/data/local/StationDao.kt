package be.vives.optijd.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Access to the cached iRail Stations. */
@Dao
interface StationDao {
    // Upsert (update on conflict) instead of REPLACE: REPLACE deletes the old row first, which the
    // RESTRICT foreign key from routes forbids for Stations that are in use.
    @Upsert
    suspend fun upsertAll(stations: List<StationEntity>)

    /** Stations whose name contains [query] (case-insensitive for ASCII), max 50, by name. */
    @Query("SELECT * FROM stations WHERE name LIKE '%' || :query || '%' ORDER BY name LIMIT 50")
    fun search(query: String): Flow<List<StationEntity>>

    @Query("SELECT * FROM stations WHERE id = :id")
    suspend fun getById(id: String): StationEntity?

    @Query("SELECT COUNT(*) FROM stations")
    suspend fun count(): Int
}
