package be.vives.optijd.data.repository

import be.vives.optijd.data.local.StationEntity
import be.vives.optijd.data.remote.createApi
import be.vives.optijd.data.remote.enqueueFixture
import be.vives.optijd.domain.model.Settings
import be.vives.optijd.domain.model.Station
import be.vives.optijd.fake.FakeSettingsRepository
import be.vives.optijd.fake.FakeStationDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class StationRepositoryImplTest {

    private val server = MockWebServer()
    private val now = Instant.parse("2026-12-04T09:00:00Z")
    private val clock = Clock.fixed(now, ZoneId.of("Europe/Brussels"))

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.close()

    private fun repository(dao: FakeStationDao, settings: FakeSettingsRepository) =
        StationRepositoryImpl(dao, server.createApi(), settings, clock)

    private fun settingsFetched(ago: Duration) = FakeSettingsRepository(
        Settings(minTransferMinutes = 2, autoLoggingEnabled = true, stationsFetchedAt = (now - ago).toEpochMilli()),
    )

    private val oneCachedStation = listOf(StationEntity("BE.NMBS.008891009", "Brugge", 51.197226, 3.216726))

    @Test
    fun ensureStationsCached_emptyCache_downloadsStationsAndRemembersWhen() = runTest {
        server.enqueueFixture("irail/stations.json")
        val dao = FakeStationDao()
        val settings = FakeSettingsRepository()

        repository(dao, settings).ensureStationsCached()

        assertEquals("/v1/stations", server.takeRequest().url.encodedPath)
        assertEquals(
            listOf(
                Station("BE.NMBS.008821006", "Antwerpen-Centraal", lat = 51.2172, lon = 4.421101),
                Station("BE.NMBS.008891009", "Brugge", lat = 51.197226, lon = 3.216726),
                Station("BE.NMBS.008892007", "Gent-Sint-Pieters", lat = 51.035896, lon = 3.710675),
            ),
            repository(dao, settings).search("").first(),
        )
        assertEquals(now.toEpochMilli(), settings.settings.value.stationsFetchedAt)
    }

    @Test
    fun ensureStationsCached_filledCacheFetched29DaysAgo_doesNothing() = runTest {
        repository(FakeStationDao(oneCachedStation), settingsFetched(Duration.ofDays(29))).ensureStationsCached()

        assertEquals(0, server.requestCount)
    }

    @Test
    fun ensureStationsCached_filledCacheFetched31DaysAgo_downloadsAgain() = runTest {
        server.enqueueFixture("irail/stations.json")
        val dao = FakeStationDao(oneCachedStation)

        repository(dao, settingsFetched(Duration.ofDays(31))).ensureStationsCached()

        assertEquals(3, dao.count())
    }

    @Test
    fun ensureStationsCached_emptyAnswer_doesNotMarkTheCacheAsFresh() = runTest {
        server.enqueue(MockResponse.Builder().body("""{"station":[]}""").build())
        val settings = FakeSettingsRepository()

        repository(FakeStationDao(), settings).ensureStationsCached()

        assertEquals(0L, settings.settings.value.stationsFetchedAt)
    }
}
