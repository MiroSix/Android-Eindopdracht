package be.vives.optijd.fake

import be.vives.optijd.data.repository.StationRepository
import be.vives.optijd.domain.model.Station
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.io.IOException

/** In-memory [StationRepository]; [ensureStationsCached] only counts calls (or throws [error]). */
class FakeStationRepository(initial: List<Station> = emptyList()) : StationRepository {

    val stations = MutableStateFlow(initial)
    var error: IOException? = null
    var ensureCount = 0
        private set

    override fun search(query: String): Flow<List<Station>> =
        stations.map { all -> all.filter { it.name.contains(query, ignoreCase = true) }.sortedBy { it.name } }

    override suspend fun ensureStationsCached() {
        ensureCount++
        error?.let { throw it }
    }
}
