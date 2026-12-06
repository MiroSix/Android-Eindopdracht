package be.vives.optijd.ui.screens.observationeditor

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import be.vives.optijd.OpTijdApplication
import be.vives.optijd.R
import be.vives.optijd.data.repository.RouteRepository
import be.vives.optijd.data.repository.TripObservationRepository
import be.vives.optijd.data.repository.WeatherRepository
import be.vives.optijd.data.settings.SettingsRepository
import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.TripObservation
import be.vives.optijd.ui.screens.CloseEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * The user's input. Number fields are kept as typed text, so invalid input can be shown and
 * corrected.
 */
data class ObservationForm(
    val routeId: Long? = null,
    val vehicleId: String = "",
    val date: LocalDate = LocalDate.ofEpochDay(0),
    val time: LocalTime = LocalTime.MIDNIGHT,
    val departureDelay: String = "0",
    val arrivalDelay: String = "0",
    val connectingDelay: String = "0",
    val transferTime: String = "",
    val platform: String = "",
    val cancelled: Boolean = false,
)

/** Inline validation messages per field; null = valid. */
data class ObservationFormErrors(
    @param:StringRes val route: Int? = null,
    @param:StringRes val vehicleId: Int? = null,
    @param:StringRes val departureDelay: Int? = null,
    @param:StringRes val arrivalDelay: Int? = null,
    @param:StringRes val connectingDelay: Int? = null,
    @param:StringRes val transferTime: Int? = null,
) {
    val isValid: Boolean
        get() = listOf(route, vehicleId, departureDelay, arrivalDelay, connectingDelay, transferTime).all { it == null }
}

/** Everything the Trip Observation Editor shows. */
data class TripObservationEditorUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = true,
    val routes: List<Route> = emptyList(),
    val form: ObservationForm = ObservationForm(),
    val errors: ObservationFormErrors = ObservationFormErrors(),
    /** The second-train fields; hidden for a Direct Route and while no Route is chosen. */
    val showTransferFields: Boolean = false,
    /** "Aansluiting gemist", recomputed on every change; null when it cannot be computed (yet). */
    val missedTransfer: Boolean? = null,
    val notFound: Boolean = false,
    val isSaving: Boolean = false,
    val closeEvent: CloseEvent? = null,
    @param:StringRes val message: Int? = null,
)

/**
 * Creates a Trip Observation by hand, or edits / deletes one (spec 04 screen 6). On save the
 * weather at the departure Station is fetched when online; new observations are `isManual`.
 */
class TripObservationEditorViewModel(
    private val observationId: Long?,
    initialRouteId: Long?,
    private val userId: String,
    private val routeRepository: RouteRepository,
    private val tripObservationRepository: TripObservationRepository,
    private val weatherRepository: WeatherRepository,
    private val settingsRepository: SettingsRepository,
    private val isOnline: Flow<Boolean>,
    private val clock: Clock,
) : ViewModel() {

    /** The observation being edited, as stored; keeps what the form does not show (isManual, weather). */
    private var original: TripObservation? = null

    private val state = MutableStateFlow(
        TripObservationEditorUiState(isEditMode = observationId != null, form = newForm(initialRouteId)),
    )

    val uiState: StateFlow<TripObservationEditorUiState> = combine(
        state,
        routeRepository.observeRoutes(userId),
        settingsRepository.settings,
    ) { state, routes, settings ->
        val route = routes.find { it.id == state.form.routeId }
        val showTransferFields = route != null && !route.isDirect
        state.copy(
            routes = routes,
            showTransferFields = showTransferFields,
            missedTransfer = if (showTransferFields) state.form.missedTransfer(settings.minTransferMinutes) else null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), state.value)

    init {
        viewModelScope.launch {
            if (observationId != null) {
                val observation = tripObservationRepository.getById(userId, observationId)
                original = observation
                if (observation == null) {
                    state.update { it.copy(notFound = true) }
                } else {
                    updateForm { observation.toForm() }
                }
            }
            state.update { it.copy(isLoading = false) }
        }
    }

    // Validation errors are only (re)computed on Save, so the change handlers just update the form.

    fun onRouteChange(routeId: Long) = updateForm { copy(routeId = routeId) }

    fun onVehicleIdChange(value: String) = updateForm { copy(vehicleId = value) }

    fun onDateChange(date: LocalDate) = updateForm { copy(date = date) }

    fun onTimeChange(time: LocalTime) = updateForm { copy(time = time) }

    fun onDepartureDelayChange(value: String) = updateForm { copy(departureDelay = value) }

    fun onArrivalDelayChange(value: String) = updateForm { copy(arrivalDelay = value) }

    fun onConnectingDelayChange(value: String) = updateForm { copy(connectingDelay = value) }

    fun onTransferTimeChange(value: String) = updateForm { copy(transferTime = value) }

    fun onPlatformChange(value: String) = updateForm { copy(platform = value) }

    fun onCancelledChange(cancelled: Boolean) = updateForm { copy(cancelled = cancelled) }

    fun onSave() {
        if (state.value.isSaving) return
        val form = state.value.form
        state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val route = routeRepository.observeRoutes(userId).first().find { it.id == form.routeId }
            val errors = validate(form, route)
            if (route == null || !errors.isValid) {
                state.update { it.copy(errors = errors, isSaving = false) }
                return@launch
            }
            try {
                val observation = form.toObservation(route, settingsRepository.settings.first().minTransferMinutes)
                if (tripObservationRepository.save(observation)) {
                    state.update { it.copy(isSaving = false, closeEvent = CloseEvent.SAVED) }
                } else {
                    state.update { it.copy(isSaving = false, message = R.string.error_observation_duplicate) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update { it.copy(isSaving = false, message = R.string.error_save_failed) }
            }
        }
    }

    fun onDelete() {
        val id = observationId ?: return
        viewModelScope.launch {
            try {
                tripObservationRepository.delete(userId, id)
                state.update { it.copy(closeEvent = CloseEvent.DELETED) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update { it.copy(message = R.string.error_save_failed) }
            }
        }
    }

    fun onMessageShown() {
        state.update { it.copy(message = null) }
    }

    private fun updateForm(change: ObservationForm.() -> ObservationForm) {
        state.update { it.copy(form = it.form.change()) }
    }

    /** A new observation starts at today and the current time (to the minute). */
    private fun newForm(routeId: Long?): ObservationForm {
        val now = clock.instant().atZone(BRUSSELS)
        return ObservationForm(routeId = routeId, date = now.toLocalDate(), time = now.toLocalTime().truncatedTo(ChronoUnit.MINUTES))
    }

    private fun validate(form: ObservationForm, route: Route?): ObservationFormErrors {
        val hasTransfer = route != null && !route.isDirect
        return ObservationFormErrors(
            route = if (route == null) R.string.error_route_missing else null,
            vehicleId = if (form.vehicleId.isBlank()) R.string.error_train_empty else null,
            departureDelay = delayError(form.departureDelay),
            arrivalDelay = delayError(form.arrivalDelay),
            connectingDelay = if (hasTransfer) delayError(form.connectingDelay) else null,
            transferTime = if (hasTransfer && (form.transferTime.trim().toIntOrNull() ?: -1) < 0) {
                R.string.error_transfer_time
            } else {
                null
            },
        )
    }

    @StringRes
    private fun delayError(value: String): Int? =
        if (value.trim().toIntOrNull() in DELAY_RANGE) null else R.string.error_delay_range

    /**
     * Builds the observation to store. A new observation gets the weather of its departure hour
     * (when online, null fields otherwise); an edited one keeps the weather stored before.
     */
    private suspend fun ObservationForm.toObservation(route: Route, minTransfer: Int): TripObservation {
        val scheduledDeparture = date.atTime(time).atZone(BRUSSELS).toInstant()
        val previous = original
        val weather = if (previous == null) fetchWeather(route, scheduledDeparture) else null
        val arrivalDelay = arrivalDelay.trim().toInt()
        val connectingDelay = if (route.isDirect) null else connectingDelay.trim().toInt()
        val transferTime = if (route.isDirect) null else transferTime.trim().toInt()
        return TripObservation(
            id = previous?.id ?: 0,
            routeId = route.id,
            // iRail short names have no spaces ("IC1832"), so a typed "ic 1832" matches the worker's.
            vehicleId = vehicleId.filterNot { it.isWhitespace() }.uppercase(),
            scheduledDeparture = scheduledDeparture,
            departureDelay = departureDelay.trim().toInt(),
            arrivalDelay = arrivalDelay,
            connectingDepartureDelay = connectingDelay,
            transferTime = transferTime,
            missedTransfer = if (route.isDirect) false else isMissed(cancelled, arrivalDelay, connectingDelay!!, transferTime!!, minTransfer),
            cancelled = cancelled,
            platform = platform.trim().ifEmpty { null },
            temperature = if (previous != null) previous.temperature else weather?.temperature,
            precipitation = if (previous != null) previous.precipitation else weather?.precipitation,
            windGusts = if (previous != null) previous.windGusts else weather?.windGusts,
            recordedAt = previous?.recordedAt ?: clock.instant(),
            isManual = previous?.isManual ?: true,
        )
    }

    /** Weather is a nice-to-have here: offline or on an error the observation is saved without it. */
    private suspend fun fetchWeather(route: Route, at: Instant): HourlyWeather? {
        if (!isOnline.first()) return null
        return try {
            weatherRepository.weatherAt(route.from, at)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        private val BRUSSELS: ZoneId = ZoneId.of("Europe/Brussels")

        /** Allowed delay in minutes (spec 04): a little early up to 5 hours late. */
        private val DELAY_RANGE = -5..300

        fun factory(observationId: Long?, routeId: Long?, userId: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val container = (this[APPLICATION_KEY] as OpTijdApplication).container
                    TripObservationEditorViewModel(
                        observationId = observationId,
                        initialRouteId = routeId,
                        userId = userId,
                        routeRepository = container.routeRepository,
                        tripObservationRepository = container.tripObservationRepository,
                        weatherRepository = container.weatherRepository,
                        settingsRepository = container.settingsRepository,
                        isOnline = container.isOnline,
                        clock = container.clock,
                    )
                }
            }
    }
}

/** Missed Transfer (spec 01): cancelled, or the first train is later than the margin S − m allows. */
private fun isMissed(cancelled: Boolean, d1: Int, d2: Int, transferTime: Int, minTransfer: Int): Boolean =
    cancelled || d1 - d2 > transferTime - minTransfer

/** Null while one of the numbers cannot be read yet (a cancelled train is always missed). */
private fun ObservationForm.missedTransfer(minTransfer: Int): Boolean? {
    if (cancelled) return true
    val d1 = arrivalDelay.trim().toIntOrNull() ?: return null
    val d2 = connectingDelay.trim().toIntOrNull() ?: return null
    val s = transferTime.trim().toIntOrNull() ?: return null
    return isMissed(false, d1, d2, s, minTransfer)
}

private fun TripObservation.toForm(): ObservationForm {
    val local = scheduledDeparture.atZone(ZoneId.of("Europe/Brussels"))
    return ObservationForm(
        routeId = routeId,
        vehicleId = vehicleId,
        date = local.toLocalDate(),
        time = local.toLocalTime().truncatedTo(ChronoUnit.MINUTES),
        departureDelay = departureDelay.toString(),
        arrivalDelay = arrivalDelay.toString(),
        connectingDelay = (connectingDepartureDelay ?: 0).toString(),
        transferTime = transferTime?.toString().orEmpty(),
        platform = platform.orEmpty(),
        cancelled = cancelled,
    )
}
