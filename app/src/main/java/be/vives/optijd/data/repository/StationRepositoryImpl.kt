package be.vives.optijd.data.repository

import be.vives.optijd.data.local.StationDao
import be.vives.optijd.data.local.toDomain
import be.vives.optijd.data.local.toEntity
import be.vives.optijd.data.remote.irail.IRailApi
import be.vives.optijd.data.remote.irail.toStationOrNull
import be.vives.optijd.domain.model.Station
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * [StationRepository] on top of Room. The Station list hardly ever changes, so it is downloaded
 * from iRail only once: when the table is still empty.
 */
class StationRepositoryImpl(
    private val stationDao: StationDao,
    private val api: IRailApi,
) : StationRepository {

    override fun search(query: String): Flow<List<Station>> =
        stationDao.search(query).map { stations -> stations.map { it.toDomain() } }

    override suspend fun ensureStationsCached() {
        if (stationDao.count() > 0) return
        val stations = api.stations().station.mapNotNull { it.toStationOrNull() }
        stationDao.upsertAll(stations.map { it.toEntity() })
    }
}
