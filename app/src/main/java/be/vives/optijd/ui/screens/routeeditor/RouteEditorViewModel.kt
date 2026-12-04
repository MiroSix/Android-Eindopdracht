package be.vives.optijd.ui.screens.routeeditor

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.serialization.saved
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import be.vives.optijd.OpTijdApplication
import be.vives.optijd.R
import be.vives.optijd.data.repository.RouteRepository
import be.vives.optijd.data.repository.StationRepository
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.Station
import be.vives.optijd.ui.screens.CloseEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalTime

/** The three Station fields of the editor. */
enum class StationField { FROM, TO, TRANSFER }

/**
 * The user's input. It is @Serializable so it is kept in SavedStateHandle and survives process
 * death. A `…Query` is the text in a Station field; the Station itself is only set once the user
 * picks one from the suggestions. Days are DayOfWeek values (1 = Monday), times minutes since midnight.
 */
@Serializable
data class RouteForm(
    val label: String = "",
    val from: Station? = null,
    val fromQuery: String = "",
    val to: Station? = null,
    val toQuery: String = "",
    val hasTransfer: Boolean = false,
    val transfer: Station? = null,
    val transferQuery: String = "",
    val days: Set<Int> = setOf(1, 2, 3, 4, 5),
    val windowStartMinute: Int = 7 * 60,
    val windowEndMinute: Int = 9 * 60,
    /** True once an existing Route was copied into the form, so a restored form is not overwritten. */
    val loaded: Boolean = false,
)

/** Inline validation messages per field; null = valid. */
data class RouteFormErrors(
    @param:StringRes val label: Int? = null,
    @param:StringRes val from: Int? = null,
    @param:StringRes val to: Int? = null,
    @param:StringRes val transfer: Int? = null,
    @param:StringRes val days: Int? = null,
    @param:StringRes val window: Int? = null,
) {
    val isValid: Boolean get() = listOf(label, from, to, transfer, days, window).all { it == null }
}

/** Everything the Route Editor shows. */
data class RouteEditorUiState(
    val isEditMode: Boolean = false,
    /** Edit mode: true until the stored Route is in the form, so nothing typed before is overwritten. */
    val isLoading: Boolean = false,
    val form: RouteForm = RouteForm(),
    val errors: RouteFormErrors = RouteFormErrors(),
    /** The Station field the user is typing in, whose [suggestions] are shown. */
    val activeField: StationField? = null,
    val suggestions: List<Station> = emptyList(),
    /** No Stations cached and offline: nothing can be picked, so saving is disabled. */
    val stationsUnavailable: Boolean = false,
    val notFound: Boolean = false,
    val isSaving: Boolean = false,
    val closeEvent: CloseEvent? = null,
    @param:StringRes val message: Int? = null,
)

/**
 * Creates a Route ([routeId] null) or edits / deletes an existing one (spec 04 screen 3).
 * Station search runs on the local Station table in Room.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RouteEditorViewModel(
    private val routeId: Long?,
    private val userId: String,
    private val routeRepository: RouteRepository,
    stationRepository: StationRepository,
    isOnline: Flow<Boolean>,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private var savedForm by savedStateHandle.saved { RouteForm() }

    private val state = MutableStateFlow(RouteEditorUiState(
            isEditMode = routeId != null,
            isLoading = routeId != null && !savedForm.loaded,
            form = savedForm,
        ),)

    // Searches only while a Station field is being typed in.
    // Keyed on field and query: other form changes do not search again, and switching fields
    // never shows the list of the previous field.
    private val suggestions: Flow<List<Station>> = state
        .map { state -> state.activeField?.let { it to state.form.queryOf(it).trim() } }
        .distinctUntilChanged()
        .flatMapLatest { search ->
            if (search == null || search.second.isEmpty()) flowOf(emptyList()) else stationRepository.search(search.second)
        }

    // search("") returns the first Stations, so an empty result means the table is empty.
    private val stationsUnavailable: Flow<Boolean> =
        combine(stationRepository.search("").map { it.isEmpty() }, isOnline) { empty, online -> empty && !online }

    val uiState: StateFlow<RouteEditorUiState> =
        combine(state, suggestions, stationsUnavailable) { state, suggestions, unavailable ->
            state.copy(
                suggestions = if (state.activeField == null) emptyList() else suggestions,
                stationsUnavailable = unavailable,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), state.value)

    init {
        if (routeId != null && !savedForm.loaded) {
            viewModelScope.launch {
                val route = routeRepository.observeRoute(userId, routeId).first()
                if (route == null) {
                    state.update { it.copy(notFound = true, isLoading = false) }
                } else {
                    updateForm { route.toForm() }
                    state.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    fun onLabelChange(label: String) {
        updateForm { copy(label = label) }
        state.update { it.copy(errors = it.errors.copy(label = null)) }
    }

    /** Typing in a Station field clears the chosen Station until a suggestion is picked again. */
    fun onStationQueryChange(field: StationField, query: String) {
        updateForm {
            when (field) {
                StationField.FROM -> copy(fromQuery = query, from = null)
                StationField.TO -> copy(toQuery = query, to = null)
                StationField.TRANSFER -> copy(transferQuery = query, transfer = null)
            }
        }
        state.update { it.copy(activeField = field, errors = it.errors.clear(field)) }
    }

    fun onStationSelected(field: StationField, station: Station) {
        updateForm {
            when (field) {
                StationField.FROM -> copy(from = station, fromQuery = station.name)
                StationField.TO -> copy(to = station, toQuery = station.name)
                StationField.TRANSFER -> copy(transfer = station, transferQuery = station.name)
            }
        }
        state.update { it.copy(activeField = null, errors = it.errors.clear(field)) }
    }

    fun onTransferToggle(hasTransfer: Boolean) {
        updateForm { copy(hasTransfer = hasTransfer) }
        state.update { it.copy(errors = it.errors.copy(transfer = null)) }
    }

    fun onDayToggle(day: DayOfWeek) {
        updateForm { copy(days = if (day.value in days) days - day.value else days + day.value) }
        state.update { it.copy(errors = it.errors.copy(days = null)) }
    }

    fun onWindowStartChange(time: LocalTime) {
        updateForm { copy(windowStartMinute = time.toSecondOfDay() / 60) }
        state.update { it.copy(errors = it.errors.copy(window = null)) }
    }

    fun onWindowEndChange(time: LocalTime) {
        updateForm { copy(windowEndMinute = time.toSecondOfDay() / 60) }
        state.update { it.copy(errors = it.errors.copy(window = null)) }
    }

    fun onSave() {
        val current = state.value
        if (current.isSaving) return
        val errors = validate(current.form)
        state.update { it.copy(errors = errors, activeField = null) }
        if (!errors.isValid) return

        state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                routeRepository.save(userId, current.form.toRoute(routeId ?: 0))
                state.update { it.copy(isSaving = false, closeEvent = CloseEvent.SAVED) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update { it.copy(isSaving = false, message = R.string.error_save_failed) }
            }
        }
    }

    /** Deletes the Route; Room also deletes its Trip Observations (cascade). */
    fun onDelete() {
        val id = routeId ?: return
        viewModelScope.launch {
            try {
                routeRepository.delete(userId, id)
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

    /** Changes the form in the UI state and in SavedStateHandle at once. */
    private fun updateForm(change: RouteForm.() -> RouteForm) {
        val form = state.value.form.change()
        savedForm = form
        state.update { it.copy(form = form) }
    }

    private fun validate(form: RouteForm): RouteFormErrors {
        val transfer = form.transfer
        return RouteFormErrors(
            label = if (form.label.isBlank()) R.string.error_label_empty else null,
            from = if (form.from == null) R.string.error_station_missing else null,
            to = when {
                form.to == null -> R.string.error_station_missing
                form.to.id == form.from?.id -> R.string.error_from_equals_to
                else -> null
            },
            transfer = when {
                !form.hasTransfer -> null
                transfer == null -> R.string.error_station_missing
                transfer.id == form.from?.id || transfer.id == form.to?.id -> R.string.error_transfer_same
                else -> null
            },
            days = if (form.days.isEmpty()) R.string.error_no_days else null,
            window = when {
                form.windowStartMinute >= form.windowEndMinute -> R.string.error_window_order
                form.windowEndMinute - form.windowStartMinute > MAX_WINDOW_MINUTES -> R.string.error_window_too_long
                else -> null
            },
        )
    }

    companion object {
        /** A Departure Window is at most 3 hours (spec 01), to limit iRail requests of the worker. */
        private const val MAX_WINDOW_MINUTES = 180

        fun factory(routeId: Long?, userId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as OpTijdApplication).container
                RouteEditorViewModel(
                    routeId = routeId,
                    userId = userId,
                    routeRepository = container.routeRepository,
                    stationRepository = container.stationRepository,
                    isOnline = container.isOnline,
                    savedStateHandle = createSavedStateHandle(),
                )
            }
        }
    }
}

private fun RouteForm.queryOf(field: StationField): String = when (field) {
    StationField.FROM -> fromQuery
    StationField.TO -> toQuery
    StationField.TRANSFER -> transferQuery
}

private fun RouteFormErrors.clear(field: StationField): RouteFormErrors = when (field) {
    StationField.FROM -> copy(from = null)
    StationField.TO -> copy(to = null)
    StationField.TRANSFER -> copy(transfer = null)
}

private fun Route.toForm() = RouteForm(
    label = label,
    from = from,
    fromQuery = from.name,
    to = to,
    toQuery = to.name,
    hasTransfer = transfer != null,
    transfer = transfer,
    transferQuery = transfer?.name.orEmpty(),
    days = travelDays.map { it.value }.toSet(),
    windowStartMinute = windowStart.toSecondOfDay() / 60,
    windowEndMinute = windowEnd.toSecondOfDay() / 60,
    loaded = true,
)

/** Only called after validation, so the required Stations are set. */
private fun RouteForm.toRoute(id: Long) = Route(
    id = id,
    label = label.trim(),
    from = requireNotNull(from),
    to = requireNotNull(to),
    transfer = if (hasTransfer) transfer else null,
    travelDays = days.map { DayOfWeek.of(it) }.toSet(),
    windowStart = LocalTime.ofSecondOfDay(windowStartMinute * 60L),
    windowEnd = LocalTime.ofSecondOfDay(windowEndMinute * 60L),
)
