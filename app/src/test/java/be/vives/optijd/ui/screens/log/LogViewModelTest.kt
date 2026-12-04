package be.vives.optijd.ui.screens.log

import androidx.lifecycle.SavedStateHandle
import be.vives.optijd.MainDispatcherRule
import be.vives.optijd.fake.FakeRouteRepository
import be.vives.optijd.fake.FakeTripObservationRepository
import be.vives.optijd.fake.TestData
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class LogViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val routes = FakeRouteRepository()
    private val observations = FakeTripObservationRepository(routes)
    private val work = routes.add("ann", TestData.route(label = "Naar het werk"))
    private val home = routes.add("ann", TestData.route(label = "Naar huis"))

    init {
        observations.add(TestData.observation(work.id, scheduledDeparture = Instant.parse("2026-12-01T06:42:00Z")))
        observations.add(TestData.observation(home.id, scheduledDeparture = Instant.parse("2026-12-02T16:10:00Z")))
    }

    private fun TestScope.viewModel(): LogViewModel {
        val viewModel = LogViewModel("ann", routes, observations, SavedStateHandle())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    @Test
    fun noFilter_showsAllObservationsNewestFirst_withRouteLabels() = runTest {
        val state = viewModel().uiState.value

        assertNull(state.selectedRouteId)
        assertEquals(listOf("Naar huis", "Naar het werk"), state.entries.map { it.routeLabel })
        assertEquals(listOf("Naar het werk", "Naar huis"), state.routes.map { it.label })
    }

    @Test
    fun filterOnDeletedRoute_fallsBackToAll() = runTest {
        val viewModel = viewModel()
        viewModel.onFilterChange(work.id)

        routes.delete("ann", work.id)

        assertNull(viewModel.uiState.value.selectedRouteId)
        assertEquals(listOf(home.id), viewModel.uiState.value.entries.map { it.observation.routeId })
    }

    @Test
    fun routeFilter_showsOnlyThatRoute_andAllResets() = runTest {
        val viewModel = viewModel()

        viewModel.onFilterChange(work.id)
        assertEquals(listOf(work.id), viewModel.uiState.value.entries.map { it.observation.routeId })

        viewModel.onFilterChange(null)
        assertEquals(2, viewModel.uiState.value.entries.size)
    }
}
