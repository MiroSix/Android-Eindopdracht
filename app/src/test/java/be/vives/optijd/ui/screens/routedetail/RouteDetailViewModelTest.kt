package be.vives.optijd.ui.screens.routedetail

import be.vives.optijd.MainDispatcherRule
import be.vives.optijd.R
import be.vives.optijd.domain.risk.LiveDelayEstimator
import be.vives.optijd.domain.risk.TransferRiskCalculator
import be.vives.optijd.domain.usecase.GetSafestDepartureUseCase
import be.vives.optijd.fake.FakeJourneyRepository
import be.vives.optijd.fake.FakeRouteRepository
import be.vives.optijd.fake.FakeTripObservationRepository
import be.vives.optijd.fake.FakeWeatherRepository
import be.vives.optijd.fake.TestData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class RouteDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val routes = FakeRouteRepository()
    private val observations = FakeTripObservationRepository(routes)
    private val journeys = FakeJourneyRepository(listOf(TestData.journey("IC1832"), TestData.journey("IC2034")))
    private val isOnline = MutableStateFlow(true)
    private val route = routes.add("ann", TestData.route())
    private val weather = FakeWeatherRepository()
    private val useCase = TransferRiskCalculator().let { transferRisk ->
        GetSafestDepartureUseCase(
            transferRisk, LiveDelayEstimator(transferRisk),
            Clock.fixed(Instant.parse("2026-12-04T06:00:00Z"), ZoneId.of("Europe/Brussels")),
        )
    }

    private fun TestScope.viewModel(routeId: Long = route.id): RouteDetailViewModel {
        val viewModel = RouteDetailViewModel(
            routeId, "ann", routes, observations, journeys, weather,
            useCase, isOnline,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    private fun addObservations(count: Int) = repeat(count) {
        // 07:42 in Brussels on the days before "now" (one per day, so none is a duplicate).
        val departure = Instant.parse("2026-12-03T06:42:00Z").minusSeconds(it * 86_400L)
        observations.add(TestData.observation(route.id, scheduledDeparture = departure))
    }

    @Test
    fun offline_doesNotRefresh_butReliabilityIsShown() = runTest {
        isOnline.value = false
        addObservations(5)

        val state = viewModel().uiState.value

        assertEquals(0, journeys.refreshCount)
        assertTrue(state.isOffline)
        assertEquals("Naar het werk", state.route?.label)
        assertEquals(5, state.reliability?.sampleSize)
    }

    @Test
    fun online_refreshesOnOpen_andShowsJourneys() = runTest {
        val state = viewModel().uiState.value

        assertEquals(1, journeys.refreshCount)
        assertEquals(listOf("IC1832", "IC2034"), state.departures?.map { it.journey.vehicleId })
        assertFalse(state.isRefreshing)
    }

    @Test
    fun comingOnline_refreshesOnce() = runTest {
        isOnline.value = false
        val viewModel = viewModel()

        isOnline.value = true

        assertEquals(1, journeys.refreshCount)
        assertNotNull(viewModel.uiState.value.departures)
    }

    @Test
    fun refreshFails_showsMessage_andKeepsNoList() = runTest {
        journeys.error = IOException("boom")

        val state = viewModel().uiState.value

        assertEquals(R.string.error_departures, state.message)
        assertTrue(state.loadFailed)
        assertNull(state.departures)
    }

    @Test
    fun tooFewObservations_reliabilityIsNull_withSampleSize() = runTest {
        addObservations(3)

        val state = viewModel().uiState.value

        assertNull(state.reliability)
        assertEquals(3, state.observationCount)
    }

    @Test
    fun stationsOfRouteChange_reloadsJourneys() = runTest {
        val viewModel = viewModel()
        assertEquals(1, journeys.refreshCount)

        routes.save("ann", route.copy(label = "Andere naam"))
        assertEquals(1, journeys.refreshCount) // only the label changed

        routes.save("ann", route.copy(to = TestData.gent, transfer = null))
        assertEquals(2, journeys.refreshCount)
        assertNotNull(viewModel.uiState.value.departures)
    }

    private fun viaGent(vehicleId: String, departure: String) = TestData.journey(vehicleId, departure).copy(
        arrivalAtTransfer = Instant.parse(departure).plusSeconds(23 * 60),
        connectingVehicleId = "IC2034",
        connectingDeparture = Instant.parse(departure).plusSeconds(29 * 60),
        connectingDepartureDelay = 0,
    )

    @Test
    fun online_showsRiskPerDeparture_andSafestDeparture() = runTest {
        // 5 observations at 07:42 (Brussels): enough history for the 07:00 slot, none for 06:00.
        addObservations(5)
        journeys.journeys = listOf(viaGent("IC1830", "2026-12-04T05:42:00Z"), viaGent("IC1832", "2026-12-04T06:42:00Z"))

        val state = viewModel().uiState.value

        val (early, inSlot) = state.departures!!
        assertNull(early.breakdown!!.finalRisk) // too little data → "?"
        assertNotNull(inSlot.breakdown!!.finalRisk)
        assertEquals("IC1832", state.safest?.journey?.vehicleId)
    }

    @Test
    fun departureClick_exposesItsBreakdown_untilDismissed() = runTest {
        addObservations(5)
        journeys.journeys = listOf(viaGent("IC1830", "2026-12-04T05:42:00Z"), viaGent("IC1832", "2026-12-04T06:42:00Z"))
        val viewModel = viewModel()
        val early = viewModel.uiState.value.departures!!.first()

        viewModel.onDepartureClick(early)

        val selected = viewModel.uiState.value.selected
        assertEquals("IC1830", selected?.journey?.vehicleId)
        assertNotNull(selected?.breakdown)
        // The Safest Departure is another one, so the dialog can point to it.
        assertEquals("IC1832", viewModel.uiState.value.safest?.journey?.vehicleId)

        viewModel.onDismissDeparture()

        assertNull(viewModel.uiState.value.selected)
    }

    @Test
    fun refresh_closesTheBreakdown_andItDoesNotReopenByItself() = runTest {
        addObservations(5)
        journeys.journeys = listOf(viaGent("IC1830", "2026-12-04T05:42:00Z"), viaGent("IC1832", "2026-12-04T06:42:00Z"))
        val viewModel = viewModel()
        viewModel.onDepartureClick(viewModel.uiState.value.departures!!.first())

        // The new list holds an equal Journey again; the old tap must not open its dialog.
        viewModel.refresh()

        assertNull(viewModel.uiState.value.selected)
    }

    @Test
    fun directRoute_departureHasNoBreakdown_soClickOpensNothing() = runTest {
        val direct = routes.add("ann", TestData.route(transfer = null))
        val viewModel = viewModel(routeId = direct.id)
        val departure = viewModel.uiState.value.departures!!.first()

        viewModel.onDepartureClick(departure)

        assertNull(departure.breakdown)
        assertNull(viewModel.uiState.value.selected)
    }

    @Test
    fun unknownRoute_isNotFound() = runTest {
        val state = viewModel(routeId = 99).uiState.value

        assertTrue(state.notFound)
        assertEquals(0, journeys.refreshCount)
    }
}
