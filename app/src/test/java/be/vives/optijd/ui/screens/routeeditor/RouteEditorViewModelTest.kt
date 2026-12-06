package be.vives.optijd.ui.screens.routeeditor

import be.vives.optijd.MainDispatcherRule
import be.vives.optijd.R
import be.vives.optijd.fake.FakeRouteRepository
import be.vives.optijd.fake.FakeStationRepository
import be.vives.optijd.fake.TestData
import be.vives.optijd.fake.TestData.antwerpen
import be.vives.optijd.fake.TestData.brugge
import be.vives.optijd.fake.TestData.gent
import be.vives.optijd.ui.screens.CloseEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalTime

class RouteEditorViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val routes = FakeRouteRepository()
    private val stations = FakeStationRepository(listOf(brugge, gent, antwerpen))
    private val isOnline = MutableStateFlow(true)

    private fun TestScope.viewModel(routeId: Long? = null): RouteEditorViewModel {
        val viewModel = RouteEditorViewModel(routeId, "ann", routes, stations, isOnline)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    /** Changes the form the way the screen does. */
    private fun RouteEditorViewModel.edit(change: RouteForm.() -> RouteForm) = onFormChange { it.change() }

    /** Fills a valid Direct Route Brugge → Antwerpen-Centraal on Monday, 07:00–09:00. */
    private fun RouteEditorViewModel.fillValidRoute() {
        edit { copy(label = "Naar het werk") }
        onStationSelected(StationField.FROM, brugge)
        onStationSelected(StationField.TO, antwerpen)
    }

    @Test
    fun typingInStationField_showsMatchingSuggestions() = runTest {
        val viewModel = viewModel()

        viewModel.onStationQueryChange(StationField.FROM, "gent")

        assertEquals(listOf(gent), viewModel.uiState.value.suggestions)
        assertEquals(StationField.FROM, viewModel.uiState.value.activeField)
    }

    @Test
    fun formChange_isAppliedToTheCurrentForm_soAPickedStationIsKept() = runTest {
        val viewModel = viewModel()
        viewModel.onStationSelected(StationField.FROM, brugge)

        viewModel.onFormChange { it.copy(label = "Naar het werk") }

        assertEquals(brugge, viewModel.uiState.value.form.from)
        assertEquals("Naar het werk", viewModel.uiState.value.form.label)
    }

    @Test
    fun selectingStation_setsItAndClosesSuggestions() = runTest {
        val viewModel = viewModel()
        viewModel.onStationQueryChange(StationField.TO, "ant")

        viewModel.onStationSelected(StationField.TO, antwerpen)

        val state = viewModel.uiState.value
        assertEquals(antwerpen, state.form.to)
        assertEquals("Antwerpen-Centraal", state.form.toQuery)
        assertNull(state.activeField)
        assertTrue(state.suggestions.isEmpty())
    }

    @Test
    fun emptyForm_showsAllRequiredErrors_andDoesNotSave() = runTest {
        val viewModel = viewModel()
        viewModel.edit { copy(days = emptySet()) }

        viewModel.onSave()

        val errors = viewModel.uiState.value.errors
        assertEquals(R.string.error_label_empty, errors.label)
        assertEquals(R.string.error_station_missing, errors.from)
        assertEquals(R.string.error_station_missing, errors.to)
        assertEquals(R.string.error_no_days, errors.days)
        assertTrue(routes.getRoutes("ann").isEmpty())
    }

    @Test
    fun fromEqualsTo_isAnError() = runTest {
        val viewModel = viewModel()
        viewModel.fillValidRoute()
        viewModel.onStationSelected(StationField.TO, brugge)

        viewModel.onSave()

        assertEquals(R.string.error_from_equals_to, viewModel.uiState.value.errors.to)
    }

    @Test
    fun transferEqualToFromOrTo_isAnError() = runTest {
        val viewModel = viewModel()
        viewModel.fillValidRoute()
        viewModel.edit { copy(hasTransfer = true) }

        viewModel.onSave()
        assertEquals(R.string.error_station_missing, viewModel.uiState.value.errors.transfer)

        viewModel.onStationSelected(StationField.TRANSFER, antwerpen)
        viewModel.onSave()
        assertEquals(R.string.error_transfer_same, viewModel.uiState.value.errors.transfer)
    }

    @Test
    fun windowStartNotBeforeEnd_isAnError() = runTest {
        val viewModel = viewModel()
        viewModel.fillValidRoute()
        viewModel.edit { copy(windowStart = LocalTime.of(9, 0)) }

        viewModel.onSave()

        assertEquals(R.string.error_window_order, viewModel.uiState.value.errors.window)
    }

    @Test
    fun windowLongerThanThreeHours_isAnError() = runTest {
        val viewModel = viewModel()
        viewModel.fillValidRoute()
        viewModel.edit { copy(windowStart = LocalTime.of(6, 0)) }
        viewModel.edit { copy(windowEnd = LocalTime.of(9, 1)) }

        viewModel.onSave()

        assertEquals(R.string.error_window_too_long, viewModel.uiState.value.errors.window)
    }

    @Test
    fun validNewRoute_isCreated_andScreenCloses() = runTest {
        val viewModel = viewModel()
        viewModel.fillValidRoute()
        viewModel.edit { copy(hasTransfer = true) }
        viewModel.onStationSelected(StationField.TRANSFER, gent)
        viewModel.edit { copy(windowStart = LocalTime.of(6, 30)) }
        viewModel.edit { copy(windowEnd = LocalTime.of(9, 30)) }

        viewModel.onSave()

        val saved = routes.getRoutes("ann").single()
        assertEquals("Naar het werk", saved.label)
        assertEquals(brugge, saved.from)
        assertEquals(antwerpen, saved.to)
        assertEquals(gent, saved.transfer)
        assertEquals(LocalTime.of(6, 30), saved.windowStart)
        assertEquals(LocalTime.of(9, 30), saved.windowEnd)
        assertEquals(CloseEvent.SAVED, viewModel.uiState.value.closeEvent)
    }

    @Test
    fun transferSwitchedOff_savesDirectRoute() = runTest {
        val viewModel = viewModel()
        viewModel.fillValidRoute()
        viewModel.edit { copy(hasTransfer = true) }
        viewModel.onStationSelected(StationField.TRANSFER, gent)
        viewModel.edit { copy(hasTransfer = false) }

        viewModel.onSave()

        assertNull(routes.getRoutes("ann").single().transfer)
    }

    @Test
    fun editMode_loadsRoute_andSaveUpdatesIt() = runTest {
        val existing = routes.add("ann", TestData.route(label = "Oud"))
        val viewModel = viewModel(routeId = existing.id)

        val form = viewModel.uiState.value.form
        assertEquals("Oud", form.label)
        assertTrue(form.hasTransfer)
        assertEquals("Gent-Sint-Pieters", form.transferQuery)

        viewModel.edit { copy(label = "Nieuw") }
        viewModel.onSave()

        val saved = routes.getRoutes("ann").single()
        assertEquals(existing.id, saved.id)
        assertEquals("Nieuw", saved.label)
    }

    @Test
    fun editModeForUnknownRoute_isNotFound() = runTest {
        val viewModel = viewModel(routeId = 42)

        assertTrue(viewModel.uiState.value.notFound)
    }

    @Test
    fun delete_removesRoute_andScreenCloses() = runTest {
        val existing = routes.add("ann", TestData.route())
        val viewModel = viewModel(routeId = existing.id)

        viewModel.onDelete()

        assertNull(routes.observeRoute("ann", existing.id).first())
        assertEquals(CloseEvent.DELETED, viewModel.uiState.value.closeEvent)
    }

    @Test
    fun noStationsAndOffline_disablesSave() = runTest {
        stations.stations.value = emptyList()
        isOnline.value = false
        val viewModel = viewModel()

        assertTrue(viewModel.uiState.value.stationsUnavailable)

        isOnline.value = true
        assertFalse(viewModel.uiState.value.stationsUnavailable)
    }
}
