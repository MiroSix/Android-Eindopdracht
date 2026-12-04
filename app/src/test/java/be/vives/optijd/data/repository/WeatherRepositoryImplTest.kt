package be.vives.optijd.data.repository

import be.vives.optijd.data.remote.createApi
import be.vives.optijd.data.remote.enqueueFixture
import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.domain.model.Station
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class WeatherRepositoryImplTest {

    private val server = MockWebServer()
    private lateinit var repository: WeatherRepositoryImpl

    private val clock = Clock.fixed(Instant.parse("2026-12-04T09:00:00Z"), ZoneId.of("Europe/Brussels"))
    private val brugge = Station("BE.NMBS.008891009", "Brugge", 51.197226, 3.216726)

    @Before
    fun setUp() {
        server.start()
        repository = WeatherRepositoryImpl(server.createApi(), clock)
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun weatherAt_returnsTheHourContainingTheInstant() = runTest {
        server.enqueueFixture("openmeteo/forecast.json")

        // 11:42 in Brussels = 10:42 UTC → the hour 11:00–12:00 local (starts at 1796378400). Open-Meteo
        // reports rain and gusts of the *preceding* hour, so the values come from its 12:00 entry.
        val weather = repository.weatherAt(brugge, Instant.parse("2026-12-04T10:42:00Z"))

        assertEquals(HourlyWeather(Instant.ofEpochSecond(1_796_378_400), 6.0, 0.2, 52.2), weather)
    }

    @Test
    fun weatherAt_sameStationSameDay_callsOpenMeteoOnce() = runTest {
        server.enqueueFixture("openmeteo/forecast.json")

        repository.weatherAt(brugge, Instant.parse("2026-12-04T09:10:00Z"))
        val second = repository.weatherAt(brugge, Instant.parse("2026-12-04T09:30:00Z"))

        assertEquals(1, server.requestCount)
        assertEquals(HourlyWeather(Instant.ofEpochSecond(1_796_374_800), 5.3, 0.7, 19.4), second)
    }

    @Test
    fun weatherAt_hourWithoutValues_hasNullFields_andOutsideTheForecast_isNull() = runTest {
        server.enqueueFixture("openmeteo/forecast.json")

        assertEquals(
            HourlyWeather(Instant.ofEpochSecond(1_796_382_000), null, null, null),
            repository.weatherAt(brugge, Instant.parse("2026-12-04T11:00:00Z")),
        )
        assertNull(repository.weatherAt(brugge, Instant.parse("2026-12-04T12:00:00Z")))
    }

    @Test
    fun weatherAt_requestsHourlyUnixTimesInBrusselsForTheStation() = runTest {
        server.enqueueFixture("openmeteo/forecast.json")

        repository.weatherAt(brugge, Instant.parse("2026-12-04T09:10:00Z"))

        val url = server.takeRequest().url
        assertEquals("/v1/forecast", url.encodedPath)
        assertEquals("51.197226", url.queryParameter("latitude"))
        assertEquals("3.216726", url.queryParameter("longitude"))
        assertEquals("temperature_2m,precipitation,wind_gusts_10m", url.queryParameter("hourly"))
        assertEquals("Europe/Brussels", url.queryParameter("timezone"))
        assertEquals("unixtime", url.queryParameter("timeformat"))
        assertEquals("1", url.queryParameter("past_days"))
        assertEquals("2", url.queryParameter("forecast_days"))
    }
}
