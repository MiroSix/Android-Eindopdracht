package be.vives.optijd.domain.usecase

import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.TripObservation
import be.vives.optijd.domain.risk.ChronicLatenessCalculator
import be.vives.optijd.domain.risk.LiveDelayEstimator
import be.vives.optijd.domain.risk.RiskTestData.brussels
import be.vives.optijd.domain.risk.RiskTestData.now
import be.vives.optijd.domain.risk.RiskTestData.obs
import be.vives.optijd.domain.risk.SkipReason
import be.vives.optijd.domain.risk.StepDetail
import be.vives.optijd.domain.risk.StepResult
import be.vives.optijd.domain.risk.TransferRiskCalculator
import be.vives.optijd.domain.risk.WeatherCategory
import be.vives.optijd.domain.risk.WeatherImpactCalculator
import be.vives.optijd.fake.TestData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.Clock
import java.time.ZoneId

class GetSafestDepartureUseCaseTest {

    private val transferRisk = TransferRiskCalculator(halfLifeDays = Double.POSITIVE_INFINITY)
    private val useCase = GetSafestDepartureUseCase(
        transferRisk = transferRisk,
        weather = WeatherImpactCalculator(),
        live = LiveDelayEstimator(transferRisk),
        chronic = ChronicLatenessCalculator(),
        clock = Clock.fixed(now, ZoneId.of("Europe/Brussels")),
    )

    private val transferRoute = TestData.route()

    /** A Journey via Gent leaving at [departure] (Brussels time) with transfer time [transferTime]. */
    private fun journey(
        vehicleId: String,
        departure: String,
        departureDelay: Int,
        transferTime: Long,
        cancelled: Boolean = false,
    ): Journey {
        val scheduled = brussels(departure)
        val arrival = scheduled.plusSeconds(23 * 60)
        return Journey(
            vehicleId = vehicleId, scheduledDeparture = scheduled, departureDelay = departureDelay,
            platform = "5", cancelled = cancelled, arrivalDelay = departureDelay,
            arrivalAtTransfer = arrival, connectingVehicleId = "IC2034",
            connectingDeparture = arrival.plusSeconds(transferTime * 60), connectingDepartureDelay = 0,
        )
    }

    private fun day(n: Int, time: String) = brussels("2026-11-%02dT%s".format(n, time))

    /**
     * The history of the worked example in spec 03 (52 observations):
     * - 20 × IC 1832 at 07:42 and 4 × IC 2034 at 07:12 = the 24 observations of the 07:00 slot.
     *   At margin 4, 5 have d1 − d2 = 8 (missed), 3 have 3 (missed only with the 1.8 rain shift),
     *   16 have ≤ 1. 11 of the 20 IC 1832 trips are late (d1 ≥ 6).
     * - 9 trips left 2–4 minutes late, 4 of them missed (the "similar" ones for live delay +3).
     * - 28 × IC 1836 at 08:42: 2 cancelled, 5 in rain (mean d1 1.8), 5 in good weather (d1 0).
     * Route late share: (11 + 2) / 52 = 25%.
     */
    private val history: List<TripObservation> = buildList {
        var d = 1
        fun ic1832(d1: Int, d2: Int, departureDelay: Int) =
            add(obs(vehicleId = "IC1832", d1 = d1, d2 = d2, departureDelay = departureDelay, scheduledDeparture = day(d++, "07:42")))
        repeat(4) { ic1832(d1 = 8, d2 = 0, departureDelay = 3) }
        ic1832(d1 = 8, d2 = 0, departureDelay = 0)
        repeat(3) { ic1832(d1 = 6, d2 = 3, departureDelay = 3) }
        repeat(2) { ic1832(d1 = 6, d2 = 5, departureDelay = 3) }
        ic1832(d1 = 6, d2 = 5, departureDelay = 0)
        repeat(9) { ic1832(d1 = 1, d2 = 0, departureDelay = 0) }

        for (n in 1..4) add(obs(vehicleId = "IC2034", scheduledDeparture = day(n, "07:12")))

        var e = 1
        fun ic1836(d1: Int = 0, cancelled: Boolean = false, precipitation: Double? = null) = add(
            obs(
                vehicleId = "IC1836", d1 = d1, cancelled = cancelled, scheduledDeparture = day(e++, "08:42"),
                precipitation = precipitation,
                temperature = precipitation?.let { 8.0 }, windGusts = precipitation?.let { 10.0 },
            ),
        )
        repeat(2) { ic1836(cancelled = true) }
        listOf(1, 2, 2, 2, 2).forEach { ic1836(d1 = it, precipitation = 1.0) }
        repeat(5) { ic1836(precipitation = 0.0) }
        repeat(16) { ic1836() }
    }

    private val rain = HourlyWeather(brussels("2026-12-04T07:00"), temperature = 8.0, precipitation = 2.4, windGusts = 10.0)

    @Test
    fun workedExample_fromSpec03() {
        val ic1832 = journey("IC1832", "2026-12-04T07:42", departureDelay = 3, transferTime = 6)
        val ic2034 = journey("IC2034", "2026-12-04T07:12", departureDelay = 0, transferTime = 12)

        val result = useCase(
            route = transferRoute,
            journeys = listOf(ic2034, ic1832),
            observations = history,
            forecast = { if (it === ic1832) rain else null },
            m = 2,
        )

        val breakdown = result.risks.single { it.journey === ic1832 }.breakdown!!
        assertEquals(0.231, (breakdown.basic as StepResult.Applied).probability, TOLERANCE)
        val weather = breakdown.weather as StepResult.Applied
        assertEquals(0.346, weather.probability, TOLERANCE)
        val weatherDetail = weather.detail as StepDetail.Weather
        assertEquals(WeatherCategory.RAIN, weatherDetail.category)
        assertEquals(1.8, weatherDetail.delta, 1e-9)
        val live = breakdown.live as StepResult.Applied
        assertEquals(0.455, live.probability, TOLERANCE)
        assertEquals(StepDetail.Live(liveDelay = 3, alpha = 0.5, similarCount = 9), live.detail)
        val chronic = (breakdown.chronic as StepResult.Applied).detail as StepDetail.Chronic
        assertEquals(0.55, chronic.pTrain, 1e-9)
        assertEquals(0.25, chronic.pRoute, 1e-9)
        assertEquals(0.5, chronic.c, 1e-9)
        assertEquals(0.600, breakdown.finalRisk!!, TOLERANCE)

        // IC 2034 at 07:12: margin 10, no weather, live +0 at departure (α 0.8), too few trips for step 4.
        val safest = result.safest!!
        assertSame(ic2034, safest.journey)
        assertEquals(0.06, safest.breakdown!!.finalRisk!!, TOLERANCE)
    }

    @Test
    fun directRoute_hasNoBreakdownAndNoSafest() {
        val direct = TestData.route(transfer = null)
        val journey = TestData.journey()

        val result = useCase(direct, listOf(journey), history, { null }, m = 2)

        assertNull(result.risks.single().breakdown)
        assertNull(result.safest)
    }

    @Test
    fun cancelledJourney_isCertainMiss_andNeverSafest() {
        val cancelled = journey("IC1832", "2026-12-04T07:42", departureDelay = 0, transferTime = 30, cancelled = true)
        val other = journey("IC2034", "2026-12-04T07:12", departureDelay = 0, transferTime = 12)
        val connectingCancelled = journey("IC1836", "2026-12-04T08:42", 0, 30).copy(connectingCancelled = true)

        val result = useCase(transferRoute, listOf(cancelled, other, connectingCancelled), history, { null }, m = 2)

        assertEquals(1.0, result.risks[0].breakdown!!.finalRisk!!, 1e-9)
        assertEquals(1.0, result.risks[2].breakdown!!.finalRisk!!, 1e-9)
        assertSame(other, result.safest!!.journey)
    }

    @Test
    fun tooLittleHistory_givesNullRisk_andNoSafest() {
        val journey = journey("IC1832", "2026-12-04T07:42", departureDelay = 3, transferTime = 6)

        val result = useCase(transferRoute, listOf(journey), history.take(3), { rain }, m = 2)

        val breakdown = result.risks.single().breakdown!!
        assertEquals(StepResult.Skipped(SkipReason.TOO_LITTLE_DATA, 3), breakdown.basic)
        assertNull(breakdown.finalRisk)
        assertNull(result.safest)
    }

    @Test
    fun weatherStep_skipReasons() {
        val journey = journey("IC1832", "2026-12-04T07:42", departureDelay = 3, transferTime = 6)
        val noWeatherHistory = history.map { it.copy(precipitation = null, temperature = null, windGusts = null) }
        val dry = rain.copy(precipitation = 0.0)

        fun weatherStep(observations: List<TripObservation>, forecast: HourlyWeather?) =
            useCase(transferRoute, listOf(journey), observations, { forecast }, m = 2).risks.single().breakdown!!.weather

        assertEquals(SkipReason.NO_WEATHER_DATA, (weatherStep(history, null) as StepResult.Skipped).reason)
        assertEquals(SkipReason.NO_BAD_WEATHER_FORECAST, (weatherStep(history, dry) as StepResult.Skipped).reason)
        assertEquals(SkipReason.TOO_LITTLE_DATA, (weatherStep(noWeatherHistory, rain) as StepResult.Skipped).reason)
    }

    @Test
    fun weatherStep_enoughWeatherHistoryButEmptyHourSlot_isSkipped() {
        // Route: 5 rainy and 5 dry trips, all in the 08:00 slot; the departure is in the empty 07:00 slot.
        val observations = (1..5).map { obs(precipitation = 2.0, scheduledDeparture = day(it, "08:42")) } +
            (6..10).map { obs(precipitation = 0.0, scheduledDeparture = day(it, "08:42")) }
        val journey = journey("IC1832", "2026-12-04T07:42", departureDelay = 0, transferTime = 6)

        val breakdown = useCase(transferRoute, listOf(journey), observations, { rain }, m = 2).risks.single().breakdown!!

        assertEquals(SkipReason.TOO_LITTLE_DATA, (breakdown.weather as StepResult.Skipped).reason)
        assertNull(breakdown.finalRisk)
    }

    @Test
    fun finalRisk_isCappedAt100Percent() {
        // Slot: 10 × IC 1832 all missed and late; route: 10 more on-time trips of another train.
        // Step 1: 11/12; live (+0, α 0.5): 11/22; c = 0.5 → (0.5·11/12 + 0.5·0.5) · 1.5 ≈ 1.06 → 1.0.
        val observations = (1..10).map { obs(vehicleId = "IC1832", d1 = 9, scheduledDeparture = day(it, "07:42")) } +
            (1..10).map { obs(vehicleId = "IC2034", scheduledDeparture = day(it, "08:42")) }
        val journey = journey("IC1832", "2026-12-04T07:42", departureDelay = 0, transferTime = 6)

        val result = useCase(transferRoute, listOf(journey), observations, { null }, m = 2)

        assertEquals(1.0, result.risks.single().breakdown!!.finalRisk!!, 1e-9)
    }

    @Test
    fun tie_earliestDepartureIsSafest() {
        val early = journey("IC1836", "2026-12-04T08:12", departureDelay = 0, transferTime = 12)
        val late = journey("IC1838", "2026-12-04T08:42", departureDelay = 0, transferTime = 12)

        // Both in the 08:00 slot with the same margin and live delay → same risk.
        val result = useCase(transferRoute, listOf(late, early), history, { null }, m = 2)

        assertSame(early, result.safest!!.journey)
    }

    private companion object {
        /** 0.5 percentage point, as spec 03 asks. */
        const val TOLERANCE = 0.005
    }
}
