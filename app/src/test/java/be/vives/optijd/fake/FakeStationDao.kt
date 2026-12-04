package be.vives.optijd.fake

import be.vives.optijd.data.local.StationDao
import be.vives.optijd.data.local.StationEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [StationDao] for unit tests, keyed by station id like the real table. */
class FakeStationDao(initial: List<StationEntity> = emptyList()) : StationDao {

    private val stations = MutableStateFlow(initial.associateBy { it.id })

    override suspend fun upsertAll(stations: List<StationEntity>) {
        this.stations.value += stations.associateBy { it.id }
    }

    override fun search(query: String): Flow<List<StationEntity>> = stations.map { all ->
        all.values.filter { it.name.contains(query, ignoreCase = true) }.sortedBy { it.name }.take(50)
    }

    override suspend fun getById(id: String): StationEntity? = stations.value[id]

    override suspend fun count(): Int = stations.value.size
}
