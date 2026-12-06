package be.vives.optijd.ui.screens.observationeditor

import be.vives.optijd.MainDispatcherRule
import be.vives.optijd.R
import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.fake.FakeRouteRepository
import be.vives.optijd.fake.FakeTripObservationRepository
import be.vives.optijd.fake.FakeWeatherRepository
import be.vives.optijd.fake.TestData
import be.vives.optijd.ui.screens.CloseEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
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
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class TripObservationEditorViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val brussels = ZoneId.of("Europe/Brussels")
    private val clock = Clock.fixed(Instant.parse("2026-12-04T08:00:00Z"), brussels)
    private val routes = FakeRouteRepository()
    private val observations = FakeTripObservationRepository(routes)
    private val weather = FakeWeatherRepository()
    private val isOnline = MutableStateFlow(true)
    private val transferRoute = routes.add("ann", TestData.route(label = "Via Gent"))
    private val directRoute = routes.add("ann", TestData.route(label = "Rechtstreeks", transfer = null))

    private fun TestScope.viewModel(observationId: Long? = null, routeId: Long? = null): TripObservationEditorViewModel {
        val viewModel = TripObservationEditorViewModel(
            observationId, routeId, "ann", routes, observations, weather, isOnline, clock,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    /** Changes the form the way the screen does. */
    private fun TripObservationEditorViewModel.edit(change: ObservationForm.() -> ObservationForm) = onFormChange { it.change() }

    @Test
    fun missedTransfer_isComputedLive() = runTest {
        val viewModel = viewModel(routeId = transferRoute.id)
        viewModel.edit { copy(transferTime = "6") } // margin = 6 − 2 = 4

        viewModel.edit { copy(arrivalDelay = "4") }
        assertEquals(false, viewModel.uiState.value.missedTransfer)

        viewModel.edit { copy(arrivalDelay = "5") }
        assertEquals(true, viewModel.uiState.value.missedTransfer)

        viewModel.edit { copy(connectingDelay = "1") }
        assertEquals(false, viewModel.uiState.value.missedTransfer)

        viewModel.edit { copy(cancelled = true) }
        assertEquals(true, viewModel.uiState.value.missedTransfer)
    }

    @Test
    fun directRoute_hidesTransferFields() = runTest {
        val viewModel = viewModel(routeId = directRoute.id)

        assertFalse(viewModel.uiState.value.showTransferFields)
        assertNull(viewModel.uiState.value.missedTransfer)

        viewModel.edit { copy(routeId = transferRoute.id) }
        assertTrue(viewModel.uiState.value.showTransferFields)
    }

    @Test
    fun invalidInput_showsErrors_andDoesNotSave() = runTest {
        val viewModel = viewModel(routeId = transferRoute.id)
        viewModel.edit { copy(departureDelay = "-6") }
        viewModel.edit { copy(arrivalDelay = "301") }
        viewModel.edit { copy(connectingDelay = "2,5") }

        viewModel.onSave()

        val errors = viewModel.uiState.value.errors
        assertEquals(R.string.error_train_empty, errors.vehicleId)
        assertEquals(R.string.error_delay_range, errors.departureDelay)
        assertEquals(R.string.error_delay_range, errors.arrivalDelay)
        assertEquals(R.string.error_delay_range, errors.connectingDelay)
        assertEquals(R.string.error_transfer_time, errors.transferTime)
        assertTrue(observations.all.isEmpty())
    }

    @Test
    fun noRouteChosen_isAnError() = runTest {
        val viewModel = viewModel()
        viewModel.edit { copy(vehicleId = "IC1832") }

        viewModel.onSave()

        assertEquals(R.string.error_route_missing, viewModel.uiState.value.errors.route)
    }

    @Test
    fun newObservation_isSavedAsManual_withWeather() = runTest {
        weather.weather = HourlyWeather(Instant.EPOCH, temperature = 3.0, precipitation = 2.4, windGusts = 20.0)
        val viewModel = viewModel(routeId = transferRoute.id)
        viewModel.edit { copy(vehicleId = "ic 1832") }
        viewModel.edit { copy(date = LocalDate.of(2026, 12, 1)) }
        viewModel.edit { copy(time = LocalTime.of(7, 42)) }
        viewModel.edit { copy(arrivalDelay = "5") }
        viewModel.edit { copy(transferTime = "6") }
        viewModel.edit { copy(platform = " 3 ") }

        viewModel.onSave()

        val saved = observations.all.single()
        assertEquals("IC1832", saved.vehicleId)
        assertEquals(Instant.parse("2026-12-01T06:42:00Z"), saved.scheduledDeparture)
        assertEquals(5, saved.arrivalDelay)
        assertEquals(0, saved.connectingDepartureDelay)
        assertEquals(6, saved.transferTime)
        assertTrue(saved.missedTransfer)
        assertEquals("3", saved.platform)
        assertEquals(2.4, saved.precipitation!!, 1e-9)
        assertTrue(saved.isManual)
        assertEquals(CloseEvent.SAVED, viewModel.uiState.value.closeEvent)
    }

    @Test
    fun offline_savesWithoutWeather() = runTest {
        weather.weather = HourlyWeather(Instant.EPOCH, 3.0, 2.4, 20.0)
        isOnline.value = false
        val viewModel = viewModel(routeId = directRoute.id)
        viewModel.edit { copy(vehicleId = "IC1832") }

        viewModel.onSave()

        val saved = observations.all.single()
        assertNull(saved.precipitation)
        assertNull(saved.transferTime)
        assertFalse(saved.missedTransfer)
    }

    @Test
    fun editingAutoLoggedObservation_keepsIsManualFalse() = runTest {
        val existing = observations.add(TestData.observation(transferRoute.id, arrivalDelay = 1))
        val viewModel = viewModel(observationId = existing.id)
        assertEquals("1", viewModel.uiState.value.form.arrivalDelay)

        viewModel.edit { copy(arrivalDelay = "7") }
        viewModel.onSave()

        val saved = observations.all.single()
        assertEquals(existing.id, saved.id)
        assertEquals(7, saved.arrivalDelay)
        assertFalse(saved.isManual)
    }

    @Test
    fun editing_keepsStoredWeather_evenWhenTheTimeChanges() = runTest {
        weather.weather = HourlyWeather(Instant.EPOCH, temperature = 3.0, precipitation = 0.0, windGusts = 20.0)
        val existing = observations.add(TestData.observation(transferRoute.id).copy(precipitation = 2.1))
        val viewModel = viewModel(observationId = existing.id)

        viewModel.edit { copy(time = LocalTime.of(23, 59)) }
        viewModel.onSave()

        val saved = observations.all.single()
        assertEquals(2.1, saved.precipitation!!, 1e-9)
        assertEquals(existing.recordedAt, saved.recordedAt)
    }

    @Test
    fun duplicate_showsMessage() = runTest {
        observations.add(TestData.observation(directRoute.id, scheduledDeparture = Instant.parse("2026-12-01T06:42:00Z")))
        val viewModel = viewModel(routeId = directRoute.id)
        viewModel.edit { copy(vehicleId = "IC1832") }
        viewModel.edit { copy(date = LocalDate.of(2026, 12, 1)) }
        viewModel.edit { copy(time = LocalTime.of(7, 42)) }

        viewModel.onSave()

        assertEquals(R.string.error_observation_duplicate, viewModel.uiState.value.message)
        assertNull(viewModel.uiState.value.closeEvent)
    }

    @Test
    fun delete_removesObservation() = runTest {
        val existing = observations.add(TestData.observation(transferRoute.id))
        val viewModel = viewModel(observationId = existing.id)

        viewModel.onDelete()

        assertTrue(observations.all.isEmpty())
        assertEquals(CloseEvent.DELETED, viewModel.uiState.value.closeEvent)
    }
}
