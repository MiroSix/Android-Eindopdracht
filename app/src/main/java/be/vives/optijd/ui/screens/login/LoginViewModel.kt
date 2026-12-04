package be.vives.optijd.ui.screens.login

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import be.vives.optijd.OpTijdApplication
import be.vives.optijd.R
import be.vives.optijd.data.auth.AuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything the Login screen shows. [message] is shown once as a Snackbar. */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isRegisterMode: Boolean = false,
    val isLoading: Boolean = false,
    @param:StringRes val emailError: Int? = null,
    @param:StringRes val passwordError: Int? = null,
    @param:StringRes val message: Int? = null,
)

/**
 * Logs in, registers, or sends a password reset mail, and turns Firebase errors into Dutch
 * messages. It does not navigate: when sign-in succeeds the auth gate in OpTijdApp switches
 * to Routes (spec 04).
 */
class LoginViewModel(
    private val authRepository: AuthRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // Email and mode survive process death via SavedStateHandle; the password deliberately not.
    private val _uiState = MutableStateFlow(
        LoginUiState(
            email = savedStateHandle[KEY_EMAIL] ?: "",
            isRegisterMode = savedStateHandle[KEY_REGISTER_MODE] ?: false,
        ),
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(email: String) {
        savedStateHandle[KEY_EMAIL] = email
        _uiState.update { it.copy(email = email, emailError = null) }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, passwordError = null) }
    }

    fun onToggleMode() {
        val registerMode = !_uiState.value.isRegisterMode
        savedStateHandle[KEY_REGISTER_MODE] = registerMode
        _uiState.update { it.copy(isRegisterMode = registerMode) }
    }

    /** Signs in, or registers in register mode, after validating both fields. */
    fun onSubmit() {
        val state = _uiState.value
        val emailError = validateEmail(state.email)
        val passwordError = if (state.password.length >= MIN_PASSWORD_LENGTH) null else R.string.login_error_password_short
        _uiState.update { it.copy(emailError = emailError, passwordError = passwordError) }
        if (emailError != null || passwordError != null) return

        // Firebase does not accept surrounding spaces in an email (keyboards often add one).
        val email = state.email.trim()
        runAuthCall(successMessage = null) {
            if (state.isRegisterMode) {
                authRepository.register(email, state.password)
            } else {
                authRepository.signIn(email, state.password)
            }
        }
    }

    /** "Wachtwoord vergeten?": sends a reset mail to the entered email; only the email is checked. */
    fun onForgotPassword() {
        val email = _uiState.value.email
        val emailError = validateEmail(email)
        _uiState.update { it.copy(emailError = emailError, passwordError = null) }
        if (emailError != null) return

        runAuthCall(successMessage = R.string.login_reset_mail_sent) {
            authRepository.sendPasswordReset(email.trim())
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    /** Runs [call] with the loading indicator on, then shows [successMessage] or the error's message. */
    private fun runAuthCall(@StringRes successMessage: Int?, call: suspend () -> Unit) {
        if (_uiState.value.isLoading) return // ignore a second tap while busy
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val message = try {
                call()
                successMessage
            } catch (e: CancellationException) {
                // The ViewModel is cleared (e.g. the auth gate removed Login after sign-in):
                // not an error, let the coroutine stop normally.
                throw e
            } catch (e: Exception) {
                messageFor(e)
            }
            _uiState.update { it.copy(isLoading = false, message = message) }
        }
    }

    /** Simple check (spec 04): text before and after an '@'. Firebase does the full check. */
    @StringRes
    private fun validateEmail(email: String): Int? {
        val trimmed = email.trim()
        val at = trimmed.indexOf('@')
        return if (at > 0 && at < trimmed.length - 1) null else R.string.login_error_email_invalid
    }

    /** Turns a Firebase exception into a Dutch message (spec 05). */
    @StringRes
    private fun messageFor(e: Exception): Int = when (e) {
        // Must come before InvalidCredentials: the weak-password exception is a subclass of it.
        is FirebaseAuthWeakPasswordException -> R.string.login_error_password_short
        is FirebaseAuthInvalidCredentialsException,
        is FirebaseAuthInvalidUserException -> R.string.login_error_wrong_credentials
        is FirebaseAuthUserCollisionException -> R.string.login_error_email_in_use
        is FirebaseNetworkException -> R.string.login_error_no_internet
        // E.g. too many attempts or an App Check rejection: no specific message in the spec.
        else -> R.string.login_error_unknown
    }

    companion object {
        private const val KEY_EMAIL = "email"
        private const val KEY_REGISTER_MODE = "registerMode"

        /** Firebase's own minimum password length. */
        private const val MIN_PASSWORD_LENGTH = 6

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as OpTijdApplication
                LoginViewModel(app.container.authRepository, createSavedStateHandle())
            }
        }
    }
}
