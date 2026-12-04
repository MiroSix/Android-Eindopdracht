package be.vives.optijd.ui.screens.insights

import be.vives.optijd.MainDispatcherRule
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.risk.ChronicLatenessCalculator
import be.vives.optijd.domain.risk.LiveDelayEstimator
import be.vives.optijd.domain.risk.ReliabilityCalculator
import be.vives.optijd.domain.risk.TransferRiskCalculator
import be.vives.optijd.domain.risk.WeatherImpactCalculator
import be.vives.optijd.domain.usecase.GetSafestDepartureUseCase
import be.vives.optijd.fake.FakeJourneyRepository
import be.vives.optijd.fake.FakeRouteRepository
import be.vives.optijd.fake.FakeSettingsRepository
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
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class InsightsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val routes = FakeRouteRepository()
    private val observations = FakeTripObservationRepository(routes)
    private val isOnline = MutableStateFlow(true)
    private val route = routes.add("ann", TestData.route())
    private val useCase = TransferRiskCalculator().let { transferRisk ->
        GetSafestDepartureUseCase(
            transferRisk, WeatherImpactCalculator(), LiveDelayEstimator(transferRisk), ChronicLatenessCalculator(),
            Clock.fixed(Instant.parse("2026-12-04T06:00:00Z"), ZoneId.of("Europe/Brussels")),
        )
    }

    /** A Journey via Gent with a 6-minute Transfer. */
    private fun viaGent(vehicleId: String, departure: String): Journey = TestData.journey(vehicleId, departure).copy(
        arrivalAtTransfer = Instant.parse(departure).plusSeconds(23 * 60),
        connectingVehicleId = "IC2034",
        connectingDeparture = Instant.parse(departure).plusSeconds(29 * 60),
        connectingDepartureDelay = 0,
    )

    // 06:42 UTC = 07:42 in Brussels, where the observations are; 05:42 has no history.
    private val inSlot = viaGent("IC1832", "2026-12-04T06:42:00Z")
    private val early = viaGent("IC1830", "2026-12-04T05:42:00Z")
    private val journeys = FakeJourneyRepository(listOf(early, inSlot))

    init {
        repeat(5) {
            val departure = Instant.parse("2026-12-03T06:42:00Z").minusSeconds(it * 86_400L)
            observations.add(TestData.observation(route.id, scheduledDeparture = departure))
        }
    }

    private fun TestScope.viewModel(departure: Journey?): InsightsViewModel {
        val viewModel = InsightsViewModel(
            route.id, "ann", departure?.vehicleId, departure?.scheduledDeparture,
            routes, observations, journeys, FakeWeatherRepository(), FakeSettingsRepository(),
            ReliabilityCalculator(), useCase, isOnline,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    @Test
    fun withoutDeparture_onlyReliability() = runTest {
        val state = viewModel(departure = null).uiState.value

        assertEquals(5, state.reliability?.sampleSize)
        assertNull(state.selected)
        assertFalse(state.departureUnavailable)
        assertEquals(0, journeys.refreshCount)
    }

    @Test
    fun departureNotYetLoaded_refreshes_andShowsBreakdownAndSafest() = runTest {
        val state = viewModel(departure = early).uiState.value

        assertEquals(1, journeys.refreshCount)
        assertEquals(early, state.selected?.journey)
        assertNotNull(state.selected?.breakdown)
        assertNull(state.selected?.breakdown?.finalRisk) // no history at 06:00
        assertEquals(inSlot, state.safest?.journey) // differs from the selected one
    }

    @Test
    fun selectedIsSafest_safestIsNotRepeated() = runTest {
        journeys.refresh(route) // already loaded by Route Detail
        val state = viewModel(departure = inSlot).uiState.value

        assertEquals(1, journeys.refreshCount)
        assertEquals(inSlot, state.selected?.journey)
        assertNull(state.safest)
    }

    @Test
    fun offlineAndNotLoaded_departureUnavailable() = runTest {
        isOnline.value = false

        val state = viewModel(departure = inSlot).uiState.value

        assertEquals(0, journeys.refreshCount)
        assertTrue(state.departureUnavailable)
        assertNull(state.selected)
    }
}
