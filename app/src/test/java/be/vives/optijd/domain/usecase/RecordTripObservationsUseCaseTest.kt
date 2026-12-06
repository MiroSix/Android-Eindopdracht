package be.vives.optijd.domain.usecase

import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route
import be.vives.optijd.fake.FakeAuthRepository
import be.vives.optijd.fake.FakeJourneyRepository
import be.vives.optijd.fake.FakeRouteRepository
import be.vives.optijd.fake.FakeSettingsRepository
import be.vives.optijd.fake.FakeTripObservationRepository
import be.vives.optijd.fake.FakeWeatherRepository
import be.vives.optijd.fake.TestData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class RecordTripObservationsUseCaseTest {

    private val user = "uid-1"

    // Friday 4 December 2026, 12:00 in Brussels (UTC+1): the 07:00–09:00 window ended 3 h ago.
    private var clock = Clock.fixed(Instant.parse("2026-12-04T11:00:00Z"), ZoneId.of("Europe/Brussels"))
    private val today = LocalDate.of(2026, 12, 4)

    private val auth = FakeAuthRepository(user)
    private val routes = FakeRouteRepository()
    private val observations = FakeTripObservationRepository(routes)
    private val journeys = FakeJourneyRepository()
    private val weather = FakeWeatherRepository()
    private val settings = FakeSettingsRepository()

    private fun useCase() =
        RecordTripObservationsUseCase(auth, routes, observations, journeys, weather, settings, clock)

    /** A Direct Route 07:00–09:00 on Fridays, owned by [user]. */
    private fun addRoute(travelDays: Set<DayOfWeek> = setOf(DayOfWeek.FRIDAY), lastLoggedDate: LocalDate? = null): Route =
        routes.add(user, TestData.route(transfer = null).copy(travelDays = travelDays, lastLoggedDate = lastLoggedDate))

    /** A direct Journey departing at [localTime] (Brussels) on [date]. */
    private fun journeyAt(localTime: String, date: LocalDate = today, vehicleId: String = "IC$localTime"): Journey =
        TestData.journey(
            vehicleId = vehicleId.replace(":", ""),
            departure = date.atTime(LocalTime.parse(localTime)).atZone(BRUSSELS).toInstant().toString(),
        )

    @Test
    fun run_logsEveryJourneyInTheWindow_andSetsLastLoggedDate() = runTest {
        val route = addRoute()
        journeys.journeys = listOf("06:50", "07:00", "07:42", "08:12", "09:00", "09:12").map { journeyAt(it) }

        useCase()()

        assertEquals(listOf("IC0700", "IC0742", "IC0812", "IC0900"), observations.all.map { it.vehicleId }.sorted())
        assertEquals(today, routes.getRoutes(user).single { it.id == route.id }.lastLoggedDate)
    }

    @Test
    fun run_transferRoute_computesMissedTransferWithCurrentMargin_andCancelledForEitherTrain() = runTest {
        routes.add(user, TestData.route(transfer = TestData.gent).copy(travelDays = setOf(DayOfWeek.FRIDAY)))
        settings.setMinTransfer(3)
        // S = 6 min: with m = 3 a Transfer is missed when d1 - d2 > 3.
        fun transferJourney(time: String, d1: Int, d2: Int, connectingCancelled: Boolean = false) =
            journeyAt(time).copy(
                arrivalDelay = d1,
                arrivalAtTransfer = journeyAt(time).scheduledDeparture.plusSeconds(25 * 60),
                connectingVehicleId = "IC3033",
                connectingDeparture = journeyAt(time).scheduledDeparture.plusSeconds(31 * 60),
                connectingDepartureDelay = d2,
                connectingCancelled = connectingCancelled,
            )
        journeys.journeys = listOf(
            transferJourney("07:10", d1 = 3, d2 = 0),
            transferJourney("07:40", d1 = 4, d2 = 0),
            transferJourney("08:10", d1 = 0, d2 = 0, connectingCancelled = true),
            journeyAt("09:30"),
        )

        useCase()()

        val byTrain = observations.all.associateBy { it.vehicleId }
        assertEquals(false, byTrain.getValue("IC0710").missedTransfer)
        assertEquals(true, byTrain.getValue("IC0740").missedTransfer)
        assertEquals(true, byTrain.getValue("IC0810").missedTransfer)
        assertEquals(true, byTrain.getValue("IC0810").cancelled)
        assertEquals(6, byTrain.getValue("IC0710").transferTime)
        assertEquals(false, byTrain.getValue("IC0710").isManual)
    }

    @Test
    fun run_storesTheWeatherOfTheDepartureHour() = runTest {
        addRoute()
        weather.weather = HourlyWeather(Instant.parse("2026-12-04T06:00:00Z"), temperature = 4.5, precipitation = 1.2, windGusts = 40.0)
        journeys.journeys = listOf(journeyAt("07:12"), journeyAt("09:30"))

        useCase()()

        val observation = observations.all.single()
        assertEquals(4.5, observation.temperature!!, 0.0)
        assertEquals(1.2, observation.precipitation!!, 0.0)
        assertEquals(40.0, observation.windGusts!!, 0.0)
        assertEquals(listOf(TestData.brugge to Instant.parse("2026-12-04T06:12:00Z")), weather.requests)
    }

    @Test
    fun run_weatherFails_logsWithoutWeather() = runTest {
        addRoute()
        weather.error = IOException("offline")
        journeys.journeys = listOf(journeyAt("07:12"), journeyAt("09:30"))

        useCase()()

        assertEquals(null, observations.all.single().temperature)
    }

    @Test
    fun run_oneRouteFails_keepsItsLastLoggedDate_andStillLogsTheOthers() = runTest {
        val failing = addRoute(lastLoggedDate = today.minusDays(7))
        val working = addRoute()
        journeys.failingRouteIds += failing.id
        journeys.journeys = listOf(journeyAt("07:12"), journeyAt("09:30"))

        val result = useCase()()

        assertEquals(today.minusDays(7), routes.getRoutes(user).single { it.id == failing.id }.lastLoggedDate)
        assertEquals(today, routes.getRoutes(user).single { it.id == working.id }.lastLoggedDate)
        assertEquals(listOf(working.id), observations.all.map { it.routeId })
        assertEquals(1, result.failures.size)
        assertFalse(result.retry)
    }

    @Test
    fun run_networkErrorForEveryRoute_asksForRetry() = runTest {
        addRoute()
        addRoute()
        journeys.error = IOException("offline")

        val result = useCase()()

        assertTrue(result.retry)
        assertEquals(2, result.failures.size)
        assertTrue(routes.getRoutes(user).all { it.lastLoggedDate == null })
    }

    @Test
    fun run_withoutSignedInUser_doesNothing() = runTest {
        addRoute()
        auth.signOut()

        val result = useCase()()

        assertEquals(RecordResult(failures = emptyList(), retry = false), result)
        assertTrue(journeys.requestedFrom.isEmpty())
    }

    @Test
    fun run_notATravelDay_logsNothing() = runTest {
        val route = addRoute(travelDays = setOf(DayOfWeek.MONDAY))
        journeys.journeys = listOf(journeyAt("07:12"))

        useCase()()

        assertTrue(observations.all.isEmpty())
        assertEquals(null, routes.getRoutes(user).single { it.id == route.id }.lastLoggedDate)
    }

    @Test
    fun run_beforeWindowEndPlusTwoHours_waits() = runTest {
        // 10:59 in Brussels: the 09:00 train may not have arrived yet.
        clock = Clock.fixed(Instant.parse("2026-12-04T09:59:00Z"), ZoneId.of("Europe/Brussels"))
        addRoute()
        journeys.journeys = listOf(journeyAt("07:12"))

        useCase()()

        assertTrue(observations.all.isEmpty())
        assertTrue(journeys.requestedFrom.isEmpty())
    }

    @Test
    fun run_logsYesterdayAndToday_whenBothAreTravelDays() = runTest {
        val route = addRoute(travelDays = setOf(DayOfWeek.THURSDAY, DayOfWeek.FRIDAY))
        journeys.journeys = listOf(journeyAt("07:12", today.minusDays(1), "IC1"), journeyAt("07:12", today, "IC2"))

        useCase()()

        assertEquals(listOf("IC1", "IC2"), observations.all.map { it.vehicleId }.sorted())
        assertEquals(today, routes.getRoutes(user).single { it.id == route.id }.lastLoggedDate)
    }

    @Test
    fun run_dayAlreadyLogged_isSkipped() = runTest {
        addRoute(lastLoggedDate = today)
        journeys.journeys = listOf(journeyAt("07:12"))

        useCase()()

        assertTrue(journeys.requestedFrom.isEmpty())
    }

    @Test
    fun secondRun_createsNoDuplicates_andKeepsAManualObservation() = runTest {
        val route = addRoute()
        journeys.journeys = listOf(journeyAt("07:12"), journeyAt("07:42"), journeyAt("09:30"))
        val manual = observations.add(
            TestData.observation(route.id, arrivalDelay = 9, scheduledDeparture = journeyAt("07:12").scheduledDeparture, vehicleId = "IC0712")
                .copy(isManual = true),
        )

        useCase()()
        // Forget the logged day, as if the worker ran again for the same day.
        routes.add(user, routes.getRoutes(user).single().copy(lastLoggedDate = null))
        useCase()()

        assertEquals(2, observations.all.size)
        assertEquals(manual, observations.all.single { it.vehicleId == "IC0712" })
    }

    @Test
    fun run_pagesFromOneMinuteAfterTheLastJourney_untilPastTheWindow() = runTest {
        addRoute()
        // Every 10 minutes from 07:00 to 09:10: 14 Journeys, 13 of them in the window (07:00 … 09:00).
        journeys.journeys = (0..13).map { journeyAt(LocalTime.of(7, 0).plusMinutes(10L * it).toString()) }

        useCase()()

        assertEquals(13, observations.all.size)
        assertEquals(
            listOf("07:00", "07:51", "08:51").map { journeyAt(it).scheduledDeparture },
            journeys.requestedFrom,
        )
    }

    @Test
    fun run_stopsAfterFiveRequests() = runTest {
        addRoute()
        // A train every minute: 6 per page never reach 09:00 within 5 requests.
        journeys.journeys = (0..120).map { journeyAt(LocalTime.of(7, 0).plusMinutes(it.toLong()).toString()) }

        useCase()()

        assertEquals(5, journeys.requestedFrom.size)
        assertEquals(30, observations.all.size)
    }

    private companion object {
        val BRUSSELS: ZoneId = ZoneId.of("Europe/Brussels")
    }
}
