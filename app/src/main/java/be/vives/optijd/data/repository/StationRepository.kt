package be.vives.optijd.data.repository

import be.vives.optijd.domain.model.Station
import kotlinx.coroutines.flow.Flow

/** Search over the cached Stations, and filling that cache from iRail. */
interface StationRepository {
    fun search(query: String): Flow<List<Station>>

    /**
     * Downloads all Stations from iRail when the cache is empty or older than 30 days;
     * otherwise does nothing. Throws on a network error.
     */
    suspend fun ensureStationsCached()
}
