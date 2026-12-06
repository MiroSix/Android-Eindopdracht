package be.vives.optijd.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import be.vives.optijd.OpTijdApplication
import be.vives.optijd.data.auth.AuthRepository
import be.vives.optijd.data.settings.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Everything the Settings screen shows. */
data class SettingsUiState(
    val isLoading: Boolean = true,
    val minTransferMinutes: Int = 0,
    val autoLoggingEnabled: Boolean = false,
    val email: String? = null,
)

/**
 * Settings (spec 04 screen 8): the minimum transfer time `m` and the auto-logging switch, stored in
 * DataStore, and the account with logout. After logout the auth gate shows Login. OpTijdApplication
 * watches the auto-logging setting and schedules or cancels the worker (spec 06).
 */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = settingsRepository.settings
        .map { SettingsUiState(
                isLoading = false,
                minTransferMinutes = it.minTransferMinutes,
                autoLoggingEnabled = it.autoLoggingEnabled,
                email = authRepository.currentEmail,
            ) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun onMinTransferChange(minutes: Int) {
        viewModelScope.launch { settingsRepository.setMinTransfer(minutes) }
    }

    fun onAutoLoggingChange(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoLogging(enabled) }
    }

    fun onSignOut() {
        authRepository.signOut()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as OpTijdApplication).container
                SettingsViewModel(container.settingsRepository, container.authRepository)
            }
        }
    }
}
