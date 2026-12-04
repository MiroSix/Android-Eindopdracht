package be.vives.optijd.data.repository

import be.vives.optijd.domain.model.Station
import kotlinx.coroutines.flow.Flow

/** Local search over the cached Stations. Filling the cache from iRail is added with spec 02. */
interface StationRepository {
    fun search(query: String): Flow<List<Station>>
}
