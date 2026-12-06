package be.vives.optijd.ui.screens.routes

import be.vives.optijd.MainDispatcherRule
import be.vives.optijd.R
import be.vives.optijd.fake.FakeAuthRepository
import be.vives.optijd.fake.FakeRouteRepository
import be.vives.optijd.fake.FakeStationRepository
import be.vives.optijd.fake.TestData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class RoutesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val routes = FakeRouteRepository()
    private val stations = FakeStationRepository()
    private val isOnline = MutableStateFlow(true)
    private val auth = FakeAuthRepository("ann")

    private fun viewModel() = RoutesViewModel("ann", routes, stations, auth, isOnline)

    @Test
    fun listsOnlyTheCurrentUsersRoutes() = runTest {
        routes.add("ann", TestData.route(label = "Naar het werk"))
        routes.add("bob", TestData.route(label = "Van Bob"))
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals(listOf("Naar het werk"), state.routes.map { it.label })
        assertFalse(state.isLoading)
    }

    @Test
    fun signOut_signsTheUserOut() = runTest {
        viewModel().onSignOut()

        assertEquals(null, auth.currentUserId.value)
    }

    @Test
    fun online_cachesStations() = runTest {
        viewModel()

        assertEquals(1, stations.ensureCount)
    }

    @Test
    fun offline_cachesStationsOnlyOnceBackOnline() = runTest {
        isOnline.value = false
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        assertEquals(0, stations.ensureCount)
        assertTrue(viewModel.uiState.value.isOffline)

        isOnline.value = true
        assertEquals(1, stations.ensureCount)
        assertFalse(viewModel.uiState.value.isOffline)
    }

    @Test
    fun stationDownloadFails_showsMessage() = runTest {
        stations.error = IOException("boom")
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        assertEquals(R.string.error_stations_download, viewModel.uiState.value.message)

        viewModel.onMessageShown()
        assertEquals(null, viewModel.uiState.value.message)
    }
}
