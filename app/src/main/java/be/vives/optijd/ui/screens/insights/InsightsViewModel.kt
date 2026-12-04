package be.vives.optijd.ui.screens.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import be.vives.optijd.OpTijdApplication
import be.vives.optijd.data.repository.RouteRepository
import be.vives.optijd.data.repository.TripObservationRepository
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.risk.Reliability
import be.vives.optijd.domain.risk.ReliabilityCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Everything the Insights screen shows. */
data class InsightsUiState(
    val isLoading: Boolean = true,
    val route: Route? = null,
    val notFound: Boolean = false,
    /** Null when there are too few Trip Observations; [observationCount] says how many there are. */
    val reliability: Reliability? = null,
    val observationCount: Int = 0,
)

/**
 * Insights of a Route (spec 04 screen 7). For now it shows the Reliability; the Transfer Risk
 * breakdown of a chosen Departure is added with the risk engine (spec 03).
 */
class InsightsViewModel(
    routeId: Long,
    userId: String,
    routeRepository: RouteRepository,
    tripObservationRepository: TripObservationRepository,
    reliabilityCalculator: ReliabilityCalculator,
) : ViewModel() {

    val uiState: StateFlow<InsightsUiState> = combine(
        routeRepository.observeRoute(userId, routeId),
        tripObservationRepository.observeForRoute(userId, routeId),
    ) { route, observations ->
        InsightsUiState(
            isLoading = false,
            route = route,
            notFound = route == null,
            reliability = reliabilityCalculator.calculate(observations),
            observationCount = observations.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState())

    companion object {
        fun factory(routeId: Long, userId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as OpTijdApplication).container
                InsightsViewModel(
                    routeId,
                    userId,
                    container.routeRepository,
                    container.tripObservationRepository,
                    ReliabilityCalculator(),
                )
            }
        }
    }
}
