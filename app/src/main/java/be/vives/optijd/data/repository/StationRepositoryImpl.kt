package be.vives.optijd.data.repository

import be.vives.optijd.data.local.StationDao
import be.vives.optijd.data.local.toDomain
import be.vives.optijd.domain.model.Station
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** [StationRepository] on top of Room. */
class StationRepositoryImpl(private val stationDao: StationDao) : StationRepository {

    override fun search(query: String): Flow<List<Station>> =
        stationDao.search(query).map { stations -> stations.map { it.toDomain() } }
}
