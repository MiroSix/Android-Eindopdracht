package be.vives.optijd.ui.screens.routedetail

import be.vives.optijd.MainDispatcherRule
import be.vives.optijd.R
import be.vives.optijd.domain.risk.ReliabilityCalculator
import be.vives.optijd.fake.FakeJourneyRepository
import be.vives.optijd.fake.FakeRouteRepository
import be.vives.optijd.fake.FakeTripObservationRepository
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
import java.time.Instant

class RouteDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val routes = FakeRouteRepository()
    private val observations = FakeTripObservationRepository(routes)
    private val journeys = FakeJourneyRepository(listOf(TestData.journey("IC1832"), TestData.journey("IC2034")))
    private val isOnline = MutableStateFlow(true)
    private val route = routes.add("ann", TestData.route())

    private fun TestScope.viewModel(routeId: Long = route.id): RouteDetailViewModel {
        val viewModel = RouteDetailViewModel(
            routeId, "ann", routes, observations, journeys, ReliabilityCalculator(), isOnline,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    private fun addObservations(count: Int) = repeat(count) {
        observations.add(TestData.observation(route.id, scheduledDeparture = Instant.ofEpochSecond(it * 86_400L)))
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
        assertEquals(listOf("IC1832", "IC2034"), state.journeys?.map { it.vehicleId })
        assertFalse(state.isRefreshing)
    }

    @Test
    fun comingOnline_refreshesOnce() = runTest {
        isOnline.value = false
        val viewModel = viewModel()

        isOnline.value = true

        assertEquals(1, journeys.refreshCount)
        assertNotNull(viewModel.uiState.value.journeys)
    }

    @Test
    fun refreshFails_showsMessage_andKeepsNoList() = runTest {
        journeys.error = IOException("boom")

        val state = viewModel().uiState.value

        assertEquals(R.string.error_departures, state.message)
        assertTrue(state.loadFailed)
        assertNull(state.journeys)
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
        assertNotNull(viewModel.uiState.value.journeys)
    }

    @Test
    fun unknownRoute_isNotFound() = runTest {
        val state = viewModel(routeId = 99).uiState.value

        assertTrue(state.notFound)
        assertEquals(0, journeys.refreshCount)
    }
}
