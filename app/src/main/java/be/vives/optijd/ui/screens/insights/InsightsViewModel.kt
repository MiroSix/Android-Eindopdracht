package be.vives.optijd.ui.screens.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import be.vives.optijd.OpTijdApplication
import be.vives.optijd.data.repository.JourneyRepository
import be.vives.optijd.data.repository.RouteRepository
import be.vives.optijd.data.repository.TripObservationRepository
import be.vives.optijd.data.repository.WeatherRepository
import be.vives.optijd.data.settings.SettingsRepository
import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.risk.DepartureRisk
import be.vives.optijd.domain.risk.Reliability
import be.vives.optijd.domain.risk.ReliabilityCalculator
import be.vives.optijd.domain.usecase.GetSafestDepartureUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

/** Everything the Insights screen shows. */
data class InsightsUiState(
    val isLoading: Boolean = true,
    val route: Route? = null,
    val notFound: Boolean = false,
    /** Null when there are too few Trip Observations; [observationCount] says how many there are. */
    val reliability: Reliability? = null,
    val observationCount: Int = 0,
    /** The tapped Departure with its risk breakdown; null without a Departure or for a Direct Route. */
    val selected: DepartureRisk? = null,
    /** The Safest Departure of the current list, only when it is not [selected]. */
    val safest: DepartureRisk? = null,
    /** The live Journeys are being loaded to find the tapped Departure. */
    val isLoadingDeparture: Boolean = false,
    /** A Departure was tapped but has no risk to show: not in the live list (offline, load failed, no
     * longer listed) or iRail gave no transfer times for it. */
    val departureUnavailable: Boolean = false,
)

/** The live part of the state, which is not in Room (ADR 0001). */
private data class LiveState(
    val journeys: List<Journey>? = null,
    val forecasts: Map<Journey, HourlyWeather?> = emptyMap(),
    val isLoading: Boolean = false,
)

/**
 * Insights of a Route (spec 04 screen 7): its Reliability and, when a Departure of a transfer Route
 * was tapped ([vehicleId] + [scheduledDeparture]), that Departure's Transfer Risk step by step.
 * The Departure is looked up in the Journeys Route Detail loaded; when missing they are refreshed.
 */
class InsightsViewModel(
    private val routeId: Long,
    private val userId: String,
    private val vehicleId: String?,
    private val scheduledDeparture: Instant?,
    private val routeRepository: RouteRepository,
    tripObservationRepository: TripObservationRepository,
    private val journeyRepository: JourneyRepository,
    private val weatherRepository: WeatherRepository,
    settingsRepository: SettingsRepository,
    reliabilityCalculator: ReliabilityCalculator,
    getSafestDeparture: GetSafestDepartureUseCase,
    private val isOnline: Flow<Boolean>,
) : ViewModel() {

    private val wantsDeparture = vehicleId != null && scheduledDeparture != null

    private val live = MutableStateFlow(
        LiveState(journeys = journeyRepository.lastJourneys(routeId), isLoading = wantsDeparture),
    )

    val uiState: StateFlow<InsightsUiState> = combine(
        routeRepository.observeRoute(userId, routeId),
        tripObservationRepository.observeForRoute(userId, routeId),
        settingsRepository.settings,
        live,
    ) { route, observations, settings, live ->
        val showRisk = wantsDeparture && route != null && !route.isDirect
        // The whole list is evaluated, so the Safest Departure is the same as on Route Detail.
        val result = if (showRisk && live.journeys != null) {
            getSafestDeparture(route!!, live.journeys, observations, { live.forecasts[it] }, settings.minTransferMinutes)
        } else null
        val selected = result?.risks?.firstOrNull { isTapped(it.journey) }
        InsightsUiState(
            isLoading = false,
            route = route,
            notFound = route == null,
            reliability = reliabilityCalculator.calculate(observations),
            observationCount = observations.size,
            selected = selected,
            safest = result?.safest?.takeIf { selected != null && it.journey != selected.journey },
            isLoadingDeparture = showRisk && live.isLoading,
            // Also when the Journey has no breakdown (e.g. iRail sent no transfer times): never an empty page.
            departureUnavailable = showRisk && !live.isLoading && selected?.breakdown == null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState())

    init {
        if (wantsDeparture) viewModelScope.launch { loadDeparture() }
    }

    /** Makes sure the tapped Departure is in the live list (refreshing when online) and loads the weather. */
    private suspend fun loadDeparture() {
        val route = routeRepository.observeRoute(userId, routeId).first()
        if (route == null || route.isDirect) {
            live.value = live.value.copy(isLoading = false)
            return
        }
        var journeys = live.value.journeys
        if (journeys?.any { isTapped(it) } != true && isOnline.first()) {
            journeys = try {
                journeyRepository.refresh(route)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                journeys // keep what we had; the screen then says the Departure is unavailable
            }
        }
        val forecasts = if (journeys == null) emptyMap() else loadForecasts(route, journeys)
        live.value = LiveState(journeys = journeys, forecasts = forecasts, isLoading = false)
    }

    /** Same as on Route Detail: weather is optional, so on an error the risk is computed without it. */
    private suspend fun loadForecasts(route: Route, journeys: List<Journey>): Map<Journey, HourlyWeather?> =
        try {
            journeys.associateWith { weatherRepository.weatherAt(route.from, it.scheduledDeparture) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyMap()
        }

    // Two Journeys can share their first train (other connecting trains); the first one is shown.
    private fun isTapped(journey: Journey) =
        journey.vehicleId == vehicleId && journey.scheduledDeparture == scheduledDeparture

    companion object {
        /** [scheduledDeparture] in epoch millis, as in the Insights NavKey. */
        fun factory(routeId: Long, userId: String, vehicleId: String?, scheduledDeparture: Long?): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val container = (this[APPLICATION_KEY] as OpTijdApplication).container
                    InsightsViewModel(
                        routeId = routeId,
                        userId = userId,
                        vehicleId = vehicleId,
                        scheduledDeparture = scheduledDeparture?.let { Instant.ofEpochMilli(it) },
                        routeRepository = container.routeRepository,
                        tripObservationRepository = container.tripObservationRepository,
                        journeyRepository = container.journeyRepository,
                        weatherRepository = container.weatherRepository,
                        settingsRepository = container.settingsRepository,
                        reliabilityCalculator = ReliabilityCalculator(),
                        getSafestDeparture = container.getSafestDeparture,
                        isOnline = container.isOnline,
                    )
                }
            }
    }
}
