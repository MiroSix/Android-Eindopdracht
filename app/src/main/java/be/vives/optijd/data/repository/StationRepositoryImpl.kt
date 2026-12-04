package be.vives.optijd.data.repository

import be.vives.optijd.data.local.StationDao
import be.vives.optijd.data.local.toDomain
import be.vives.optijd.data.local.toEntity
import be.vives.optijd.data.remote.irail.IRailApi
import be.vives.optijd.data.remote.irail.toStationOrNull
import be.vives.optijd.data.settings.SettingsRepository
import be.vives.optijd.domain.model.Station
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Duration

/**
 * [StationRepository] on top of Room. The Station list rarely changes, so it is downloaded from
 * iRail only when the table is empty or the last download is older than 30 days.
 */
class StationRepositoryImpl(
    private val stationDao: StationDao,
    private val api: IRailApi,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock,
) : StationRepository {

    override fun search(query: String): Flow<List<Station>> =
        stationDao.search(query).map { stations -> stations.map { it.toDomain() } }

    override suspend fun ensureStationsCached() {
        val fetchedAt = settingsRepository.settings.first().stationsFetchedAt
        val now = clock.millis()
        if (stationDao.count() > 0 && now - fetchedAt < MAX_AGE.toMillis()) return

        val stations = api.stations().station.mapNotNull { it.toStationOrNull() }
        stationDao.upsertAll(stations.map { it.toEntity() })
        // An empty answer is a hiccup at iRail, not "no stations": try again next time.
        if (stations.isNotEmpty()) settingsRepository.setStationsFetchedAt(now)
    }

    private companion object {
        val MAX_AGE: Duration = Duration.ofDays(30)
    }
}
