package be.vives.optijd.ui.screens.log

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import be.vives.optijd.OpTijdApplication
import be.vives.optijd.data.repository.RouteRepository
import be.vives.optijd.data.repository.TripObservationRepository
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.TripObservation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/** One row of the Log: the observation plus what the row needs to know about its Route. */
data class LogEntry(
    val observation: TripObservation,
    val routeLabel: String,
    val isDirectRoute: Boolean,
)

/** Everything the Log screen shows. [selectedRouteId] null = the "Alle" filter. */
data class LogUiState(
    val isLoading: Boolean = true,
    val routes: List<Route> = emptyList(),
    val selectedRouteId: Long? = null,
    val entries: List<LogEntry> = emptyList(),
)

/** The Log (spec 04 screen 5): the user's Trip Observations, newest first, filterable per Route. */
@OptIn(ExperimentalCoroutinesApi::class)
class LogViewModel(
    userId: String,
    routeRepository: RouteRepository,
    tripObservationRepository: TripObservationRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // In SavedStateHandle, so the chosen filter survives process death.
    private val selectedRouteId: StateFlow<Long?> = savedStateHandle.getStateFlow(KEY_ROUTE_ID, null)

    private val routes = routeRepository.observeRoutes(userId)

    private val observations = combine(selectedRouteId, routes) { selected, routes ->
        selected?.takeIf { id -> routes.any { it.id == id } }
    }.distinctUntilChanged().flatMapLatest { routeId ->
        tripObservationRepository.observeForUser(userId, routeId)
    }

    val uiState: StateFlow<LogUiState> = combine(
        routes,
        selectedRouteId,
        observations,
    ) { routes, selected, observations ->
        val routesById = routes.associateBy { it.id }
        LogUiState(
            isLoading = false,
            routes = routes,
            // A filter on a Route that was deleted meanwhile falls back to "Alle".
            selectedRouteId = selected?.takeIf { it in routesById },
            entries = observations.map { observation ->
                val route = routesById[observation.routeId]
                LogEntry(observation, route?.label.orEmpty(), route?.isDirect ?: true)
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LogUiState())

    /** [routeId] null shows all Routes. */
    fun onFilterChange(routeId: Long?) {
        savedStateHandle[KEY_ROUTE_ID] = routeId
    }

    companion object {
        private const val KEY_ROUTE_ID = "routeId"

        fun factory(userId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as OpTijdApplication).container
                LogViewModel(
                    userId,
                    container.routeRepository,
                    container.tripObservationRepository,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
