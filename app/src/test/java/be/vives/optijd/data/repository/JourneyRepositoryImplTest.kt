package be.vives.optijd.data.repository

import be.vives.optijd.data.remote.createApi
import be.vives.optijd.data.remote.enqueueFixture
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.Station
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

class JourneyRepositoryImplTest {

    private val server = MockWebServer()
    private lateinit var repository: JourneyRepositoryImpl

    // 10:00 in Brussels (UTC+1 in December).
    private val clock = Clock.fixed(Instant.parse("2026-12-04T09:00:00Z"), ZoneId.of("Europe/Brussels"))

    private val brugge = Station("BE.NMBS.008891009", "Brugge", 51.197226, 3.216726)
    private val antwerpen = Station("BE.NMBS.008821006", "Antwerpen-Centraal", 51.2172, 4.421101)
    private val gent = Station("BE.NMBS.008892007", "Gent-Sint-Pieters", 51.035896, 3.710675)

    private fun route(transfer: Station?) = Route(
        id = 7,
        label = "Naar het werk",
        from = brugge,
        to = antwerpen,
        transfer = transfer,
        travelDays = setOf(DayOfWeek.FRIDAY),
        windowStart = LocalTime.of(10, 0),
        windowEnd = LocalTime.of(11, 0),
    )

    @Before
    fun setUp() {
        server.start()
        repository = JourneyRepositoryImpl(server.createApi(), clock)
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun refresh_directRoute_keepsOnlyConnectionsWithoutVias() = runTest {
        server.enqueueFixture("irail/connections.json")

        val journeys = repository.refresh(route(transfer = null))

        assertEquals(
            listOf(
                Journey(
                    vehicleId = "IC1811",
                    scheduledDeparture = Instant.ofEpochSecond(1_796_379_900),
                    departureDelay = 2,
                    platform = "5",
                    cancelled = false,
                    arrivalDelay = 3,
                ),
                Journey(
                    vehicleId = "IC1812",
                    scheduledDeparture = Instant.ofEpochSecond(1_796_383_500),
                    departureDelay = 0,
                    platform = null,
                    cancelled = true,
                    arrivalDelay = 0,
                ),
            ),
            journeys,
        )
    }

    @Test
    fun refresh_transferRoute_keepsOnlyTheSingleViaAtTheTransferStation() = runTest {
        // The fixture also has a direct connection, one via Brussel-Zuid (wrong station) and one
        // with two vias: all three must be rejected.
        server.enqueueFixture("irail/connections.json")

        val journeys = repository.refresh(route(transfer = gent))

        assertEquals(
            listOf(
                Journey(
                    vehicleId = "IC1511",
                    scheduledDeparture = Instant.ofEpochSecond(1_796_380_200),
                    departureDelay = 1,
                    platform = "8",
                    cancelled = false,
                    arrivalDelay = 4,
                    arrivalAtTransfer = Instant.ofEpochSecond(1_796_381_820),
                    connectingVehicleId = "IC3033",
                    connectingDeparture = Instant.ofEpochSecond(1_796_382_540),
                    connectingDepartureDelay = 0,
                    connectingCancelled = false,
                ),
            ),
            journeys,
        )
        assertEquals(12, journeys.single().transferTime)
    }

    @Test
    fun refresh_requestsConnectionsFromNowInBelgianTime() = runTest {
        server.enqueueFixture("irail/connections.json")

        repository.refresh(route(transfer = null))

        val url = server.takeRequest().url
        assertEquals("/v1/connections", url.encodedPath)
        assertEquals("BE.NMBS.008891009", url.queryParameter("from"))
        assertEquals("BE.NMBS.008821006", url.queryParameter("to"))
        assertEquals("041226", url.queryParameter("date"))
        assertEquals("1000", url.queryParameter("time"))
        assertEquals("departure", url.queryParameter("timesel"))
        assertEquals("6", url.queryParameter("results"))
        assertEquals("json", url.queryParameter("format"))
        assertEquals("nl", url.queryParameter("lang"))
    }

    @Test
    fun refresh_sendsGenericUserAgent() = runTest {
        server.enqueueFixture("irail/connections.json")

        repository.refresh(route(transfer = null))

        assertEquals("OpTijd/1.0 (Android)", server.takeRequest().headers["User-Agent"])
    }

    @Test
    fun lastJourneys_beforeAnyRefresh_isNull() {
        assertNull(repository.lastJourneys(7))
    }

    @Test
    fun lastJourneys_afterFailedRefresh_keepsThePreviousList() = runTest {
        server.enqueueFixture("irail/connections.json")
        val first = repository.refresh(route(transfer = null))
        server.enqueue(MockResponse.Builder().code(500).build())

        assertThrows(HttpException::class.java) { runBlocking { repository.refresh(route(transfer = null)) } }

        assertEquals(first, repository.lastJourneys(7))
    }

    @Test
    fun refresh_skipsConnectionsWithUnusableData_andTreatsEmptyViasAsDirect() = runTest {
        fun stop(time: String, vehicle: String?) =
            """{"stationinfo":{"id":"BE.NMBS.008891009"},"time":"$time","delay":"0","platform":"1","canceled":"0"""" +
                (vehicle?.let { ""","vehicleinfo":{"shortname":"$it"}""" } ?: "") + "}"
        val json = """{"connection":[
            {"departure":${stop("", "IC 1")},"arrival":${stop("1796385900", "IC 1")}},
            {"departure":${stop("1796379900", null)},"arrival":${stop("1796385900", null)}},
            {"departure":${stop("1796379900", "IC 3")},"arrival":${stop("1796385900", "IC 3")},"vias":{"number":"0","via":[]}}
        ]}"""
        server.enqueue(MockResponse.Builder().body(json).build())

        val journeys = repository.refresh(route(transfer = null))

        assertEquals(listOf("IC3"), journeys.map { it.vehicleId })
    }

    @Test
    fun journeysFrom_requestsTheGivenTimeInBelgianTime_andDoesNotChangeLastJourneys() = runTest {
        server.enqueueFixture("irail/connections.json")

        // 06:30 UTC = 07:30 in Brussels, the day before the clock's date.
        val journeys = repository.journeysFrom(route(transfer = null), Instant.parse("2026-12-03T06:30:00Z"))

        val url = server.takeRequest().url
        assertEquals("031226", url.queryParameter("date"))
        assertEquals("0730", url.queryParameter("time"))
        assertEquals(listOf("IC1811", "IC1812"), journeys.map { it.vehicleId })
        assertNull(repository.lastJourneys(7))
    }
}
