package be.vives.optijd.data.repository

import be.vives.optijd.data.local.StationEntity
import be.vives.optijd.data.remote.createApi
import be.vives.optijd.data.remote.enqueueFixture
import be.vives.optijd.domain.model.Station
import be.vives.optijd.fake.FakeStationDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class StationRepositoryImplTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.close()

    private fun repository(dao: FakeStationDao) = StationRepositoryImpl(dao, server.createApi())

    @Test
    fun ensureStationsCached_emptyCache_downloadsStations() = runTest {
        server.enqueueFixture("irail/stations.json")
        val dao = FakeStationDao()

        repository(dao).ensureStationsCached()

        assertEquals("/v1/stations", server.takeRequest().url.encodedPath)
        assertEquals(
            listOf(
                Station("BE.NMBS.008821006", "Antwerpen-Centraal", lat = 51.2172, lon = 4.421101),
                Station("BE.NMBS.008891009", "Brugge", lat = 51.197226, lon = 3.216726),
                Station("BE.NMBS.008892007", "Gent-Sint-Pieters", lat = 51.035896, lon = 3.710675),
            ),
            repository(dao).search("").first(),
        )
    }

    @Test
    fun ensureStationsCached_filledCache_doesNothing() = runTest {
        val cached = listOf(StationEntity("BE.NMBS.008891009", "Brugge", 51.197226, 3.216726))

        repository(FakeStationDao(cached)).ensureStationsCached()

        assertEquals(0, server.requestCount)
    }
}
