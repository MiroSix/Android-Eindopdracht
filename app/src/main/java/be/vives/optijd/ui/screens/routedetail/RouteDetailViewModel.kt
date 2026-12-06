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
import be.vives.optijd.data.repository.WeatherRepository
import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.MIN_TRANSFER_MINUTES
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.risk.DepartureRisk
import be.vives.optijd.domain.risk.Reliability
import be.vives.optijd.domain.risk.ReliabilityCalculator
import be.vives.optijd.domain.usecase.GetSafestDepartureUseCase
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
    /** The live Journeys with their Transfer Risk; null until Journeys were loaded once. */
    val departures: List<DepartureRisk>? = null,
    /** The Departure with the lowest Transfer Risk, highlighted in the list; null when none has a risk. */
    val safest: DepartureRisk? = null,
    val isRefreshing: Boolean = false,
    /** The last refresh failed and there is no list to show. */
    val loadFailed: Boolean = false,
    /** The tapped Departure whose risk breakdown is shown in a dialog; null when no dialog is open. */
    val selected: DepartureRisk? = null,
    @param:StringRes val message: Int? = null,
)

/** The live part of the state, which is not in Room (ADR 0001). */
private data class LiveState(
    val journeys: List<Journey>? = null,
    /** Weather in the hour of each Journey at the departure Station; missing = unknown. */
    val forecasts: Map<Journey, HourlyWeather?> = emptyMap(),
    /** The tapped Journey. Kept as a Journey, so its risk is recomputed when the Log or weather changes. */
    val selected: Journey? = null,
    val isRefreshing: Boolean = false,
    val loadFailed: Boolean = false,
    @param:StringRes val message: Int? = null,
)

/**
 * Route Detail (spec 04 screen 4): the Route and its Reliability come from Room and work offline;
 * live Journeys come from iRail and are refreshed on open (when online) and on request. After a
 * refresh the forecast is loaded and the risk engine gives each Departure its Transfer Risk; it is
 * recomputed whenever the Log changes. Tapping a Departure opens its risk breakdown in a dialog.
 */
class RouteDetailViewModel(
    private val routeId: Long,
    private val userId: String,
    private val routeRepository: RouteRepository,
    tripObservationRepository: TripObservationRepository,
    private val journeyRepository: JourneyRepository,
    private val weatherRepository: WeatherRepository,
    getSafestDeparture: GetSafestDepartureUseCase,
    private val isOnline: Flow<Boolean>,
) : ViewModel() {

    private val live = MutableStateFlow(LiveState())

    private var refreshJob: Job? = null

    val uiState: StateFlow<RouteDetailUiState> = combine(
        routeRepository.observeRoute(userId, routeId),
        tripObservationRepository.observeForRoute(userId, routeId),
        isOnline,
        live,
    ) { route, observations, online, live ->
        val result = if (route == null || live.journeys == null) null
        else getSafestDeparture(route, live.journeys, observations, { live.forecasts[it] }, MIN_TRANSFER_MINUTES)
        RouteDetailUiState(
            isLoading = false,
            route = route,
            notFound = route == null,
            isOffline = !online,
            reliability = ReliabilityCalculator.calculate(observations),
            observationCount = observations.size,
            departures = result?.risks,
            safest = result?.safest,
            isRefreshing = live.isRefreshing,
            loadFailed = live.loadFailed,
            // Gone after a refresh replaced the list: the dialog then closes.
            selected = result?.risks?.firstOrNull { it.journey == live.selected },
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
                    live.update { it.copy(journeys = null, selected = null, isRefreshing = false, loadFailed = false) }
                    refresh()
                }
        }
    }

    /**
     * Loads the next Journeys from iRail and the weather at their departure. Does nothing while
     * offline or already refreshing.
     */
    fun refresh() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            val route = routeRepository.observeRoute(userId, routeId).first() ?: return@launch
            if (!isOnline.first()) return@launch
            live.update { it.copy(isRefreshing = true) }
            val journeys = try {
                journeyRepository.refresh(route)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The old list (if any) stays visible; the error is shown as a Snackbar.
                live.update {
                    it.copy(isRefreshing = false, loadFailed = it.journeys == null, message = R.string.error_departures)
                }
                return@launch
            }
            // Show the Departures right away; the weather (optional) follows and then refines the risks.
            live.update { it.copy(journeys = journeys, forecasts = emptyMap(), selected = null, isRefreshing = false, loadFailed = false) }
            val forecasts = loadForecasts(route, journeys)
            live.update { it.copy(forecasts = forecasts) }
        }
    }

    /**
     * The weather in the hour of each Journey at the departure Station (one Open-Meteo call, the
     * repository caches it). Weather is optional: on an error the risk is computed without it.
     * A Direct Route has no Transfer Risk, so it needs no weather.
     */
    private suspend fun loadForecasts(route: Route, journeys: List<Journey>): Map<Journey, HourlyWeather?> {
        if (route.isDirect) return emptyMap()
        return try {
            journeys.associateWith { weatherRepository.weatherAt(route.from, it.scheduledDeparture) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyMap()
        }
    }

    /** Opens the risk breakdown of [departure]. A Direct Route has no breakdown, so nothing opens. */
    fun onDepartureClick(departure: DepartureRisk) {
        if (departure.breakdown == null) return
        live.update { it.copy(selected = departure.journey) }
    }

    fun onDismissDeparture() {
        live.update { it.copy(selected = null) }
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
                    weatherRepository = container.weatherRepository,
                    getSafestDeparture = container.getSafestDeparture,
                    isOnline = container.isOnline,
                )
            }
        }
    }
}
