package be.vives.optijd.ui.screens.routes

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import be.vives.optijd.OpTijdApplication
import be.vives.optijd.R
import be.vives.optijd.data.auth.AuthRepository
import be.vives.optijd.data.repository.RouteRepository
import be.vives.optijd.data.repository.StationRepository
import be.vives.optijd.domain.model.Route
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Everything the My Routes screen shows. [message] is shown once as a Snackbar. */
data class RoutesUiState(
    val routes: List<Route> = emptyList(),
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    @param:StringRes val message: Int? = null,
)

/**
 * My Routes: observes the signed-in user's Routes from Room, and fills the Station cache once the
 * device is online, so the Route Editor can search Stations (spec 04 screen 2). Logout is here too.
 */
class RoutesViewModel(
    userId: String,
    routeRepository: RouteRepository,
    private val stationRepository: StationRepository,
    private val authRepository: AuthRepository,
    isOnline: Flow<Boolean>,
) : ViewModel() {

    private val message = MutableStateFlow<Int?>(null)

    val uiState: StateFlow<RoutesUiState> = combine(
        routeRepository.observeRoutes(userId),
        isOnline,
        message,
    ) { routes, online, message ->
        RoutesUiState(routes = routes, isLoading = false, isOffline = !online, message = message)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RoutesUiState())

    init {
        viewModelScope.launch {
            // Waits until the device is online: when the app starts offline, the download
            // happens as soon as the connection is back.
            isOnline.first { it }
            try {
                stationRepository.ensureStationsCached()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message.value = R.string.error_stations_download
            }
        }
    }

    /** Signs out; the auth gate in OpTijdApp then shows Login. */
    fun onSignOut() {
        authRepository.signOut()
    }

    fun onMessageShown() {
        message.value = null
    }

    companion object {
        fun factory(userId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as OpTijdApplication).container
                RoutesViewModel(
                    userId, container.routeRepository, container.stationRepository, container.authRepository, container.isOnline,
                )
            }
        }
    }
}
