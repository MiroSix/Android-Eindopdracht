package be.vives.optijd.ui.screens.routedetail

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import be.vives.optijd.OpTijdApplication
import be.vives.optijd.R
import be.vives.optijd.data.repository.JourneyRepository
import be.vives.optijd.data.repository.RouteRepository
import be.vives.optijd.data.repository.TripObservationRepository
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.risk.Reliability
import be.vives.optijd.domain.risk.ReliabilityCalculator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything the Route Detail screen shows. [message] is shown once as a Snackbar. */
data class RouteDetailUiState(
    val isLoading: Boolean = true,
    val route: Route? = null,
    val notFound: Boolean = false,
    val isOffline: Boolean = false,
    /** Null when there are too few Trip Observations; [observationCount] says how many there are. */
    val reliability: Reliability? = null,
    val observationCount: Int = 0,
    /** Null until Journeys were loaded once. */
    val journeys: List<Journey>? = null,
    val isRefreshing: Boolean = false,
    /** The last refresh failed and there is no list to show. */
    val loadFailed: Boolean = false,
    @param:StringRes val message: Int? = null,
)

/** The live part of the state, which is not in Room (ADR 0001). */
private data class LiveState(
    val journeys: List<Journey>? = null,
    val isRefreshing: Boolean = false,
    val loadFailed: Boolean = false,
    @param:StringRes val message: Int? = null,
)

/**
 * Route Detail (spec 04 screen 4): the Route and its Reliability come from Room and work offline;
 * live Journeys come from iRail and are refreshed on open (when online) and on request.
 * Transfer Risk per Departure is added with the risk engine (spec 03).
 */
class RouteDetailViewModel(
    private val routeId: Long,
    private val userId: String,
    private val routeRepository: RouteRepository,
    tripObservationRepository: TripObservationRepository,
    private val journeyRepository: JourneyRepository,
    reliabilityCalculator: ReliabilityCalculator,
    private val isOnline: Flow<Boolean>,
) : ViewModel() {

    // Starts with the Journeys loaded earlier (e.g. before rotating), kept in memory by the repository.
    private val live = MutableStateFlow(LiveState(journeys = journeyRepository.lastJourneys(routeId)))

    private var refreshJob: Job? = null

    val uiState: StateFlow<RouteDetailUiState> = combine(
        routeRepository.observeRoute(userId, routeId),
        tripObservationRepository.observeForRoute(userId, routeId),
        isOnline,
        live,
    ) { route, observations, online, live ->
        RouteDetailUiState(
            isLoading = false,
            route = route,
            notFound = route == null,
            isOffline = !online,
            reliability = reliabilityCalculator.calculate(observations),
            observationCount = observations.size,
            journeys = live.journeys,
            isRefreshing = live.isRefreshing,
            loadFailed = live.loadFailed,
            message = live.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RouteDetailUiState())

    init {
        // Auto-refresh on open; when offline, as soon as the connection is back.
        viewModelScope.launch {
            isOnline.first { it }
            refresh()
        }
        // After the Route was edited (this screen stays on the back stack under the editor) the old
        // list belongs to other Stations: drop it and load the Journeys of the new Stations.
        viewModelScope.launch {
            routeRepository.observeRoute(userId, routeId)
                .filterNotNull()
                .map { Triple(it.from.id, it.to.id, it.transfer?.id) }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    refreshJob?.cancel()
                    live.update { it.copy(journeys = null, isRefreshing = false, loadFailed = false) }
                    refresh()
                }
        }
    }

    /** Loads the next Journeys from iRail. Does nothing while offline or already refreshing. */
    fun refresh() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            val route = routeRepository.observeRoute(userId, routeId).first() ?: return@launch
            if (!isOnline.first()) return@launch
            live.update { it.copy(isRefreshing = true) }
            try {
                val journeys = journeyRepository.refresh(route)
                live.update { it.copy(journeys = journeys, isRefreshing = false, loadFailed = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The old list (if any) stays visible; the error is shown as a Snackbar.
                live.update {
                    it.copy(isRefreshing = false, loadFailed = it.journeys == null, message = R.string.error_departures)
                }
            }
        }
    }

    fun onMessageShown() {
        live.update { it.copy(message = null) }
    }

    companion object {
        fun factory(routeId: Long, userId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as OpTijdApplication).container
                RouteDetailViewModel(
                    routeId = routeId,
                    userId = userId,
                    routeRepository = container.routeRepository,
                    tripObservationRepository = container.tripObservationRepository,
                    journeyRepository = container.journeyRepository,
                    reliabilityCalculator = ReliabilityCalculator(),
                    isOnline = container.isOnline,
                )
            }
        }
    }
}
