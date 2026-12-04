package be.vives.optijd.ui.screens.login

import androidx.lifecycle.SavedStateHandle
import be.vives.optijd.MainDispatcherRule
import be.vives.optijd.R
import be.vives.optijd.fake.FakeAuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val auth = FakeAuthRepository()
    private val viewModel = LoginViewModel(auth, SavedStateHandle())

    @Test
    fun validCredentials_signIn() {
        viewModel.onEmailChange("ann@example.com")
        viewModel.onPasswordChange("secret1")

        viewModel.onSubmit()

        assertEquals("ann@example.com" to "secret1", auth.lastSignIn)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun emailWithoutAt_showsEmailError_andDoesNotSignIn() {
        viewModel.onEmailChange("ann.example.com")
        viewModel.onPasswordChange("secret1")

        viewModel.onSubmit()

        assertEquals(R.string.login_error_email_invalid, viewModel.uiState.value.emailError)
        assertNull(auth.lastSignIn)
    }

    @Test
    fun emailWithNothingAfterAt_showsEmailError() {
        viewModel.onEmailChange(" ann@ ")
        viewModel.onPasswordChange("secret1")

        viewModel.onSubmit()

        assertEquals(R.string.login_error_email_invalid, viewModel.uiState.value.emailError)
        assertNull(auth.lastSignIn)
    }

    @Test
    fun emailWithSurroundingSpaces_isTrimmed() {
        viewModel.onEmailChange(" ann@example.com ")
        viewModel.onPasswordChange("secret1")

        viewModel.onSubmit()

        assertEquals("ann@example.com" to "secret1", auth.lastSignIn)
    }

    @Test
    fun passwordShorterThan6_showsPasswordError_andDoesNotSignIn() {
        viewModel.onEmailChange("ann@example.com")
        viewModel.onPasswordChange("12345")

        viewModel.onSubmit()

        assertEquals(R.string.login_error_password_short, viewModel.uiState.value.passwordError)
        assertNull(viewModel.uiState.value.emailError)
        assertNull(auth.lastSignIn)
    }

    @Test
    fun wrongPassword_showsWrongCredentialsMessage() {
        auth.error = FirebaseAuthInvalidCredentialsException("ERROR_INVALID_CREDENTIAL", "bad")

        signInWithValidInput()

        assertEquals(R.string.login_error_wrong_credentials, viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun registerMode_createsAccount() {
        viewModel.onToggleMode()

        signInWithValidInput()

        assertTrue(viewModel.uiState.value.isRegisterMode)
        assertEquals("ann@example.com" to "secret1", auth.lastRegister)
        assertNull(auth.lastSignIn)
    }

    @Test
    fun unknownUser_showsWrongCredentialsMessage() {
        auth.error = FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "no user")

        signInWithValidInput()

        assertEquals(R.string.login_error_wrong_credentials, viewModel.uiState.value.message)
    }

    @Test
    fun existingAccount_showsEmailInUseMessage() {
        auth.error = FirebaseAuthUserCollisionException("ERROR_EMAIL_ALREADY_IN_USE", "taken")
        viewModel.onToggleMode()

        signInWithValidInput()

        assertEquals(R.string.login_error_email_in_use, viewModel.uiState.value.message)
    }

    @Test
    fun weakPassword_showsPasswordLengthMessage() {
        // Subclass of FirebaseAuthInvalidCredentialsException: must not show "wrong password".
        auth.error = FirebaseAuthWeakPasswordException("ERROR_WEAK_PASSWORD", "weak", "too short")
        viewModel.onToggleMode()

        signInWithValidInput()

        assertEquals(R.string.login_error_password_short, viewModel.uiState.value.message)
    }

    @Test
    fun offline_showsNoInternetMessage() {
        auth.error = FirebaseNetworkException("offline")

        signInWithValidInput()

        assertEquals(R.string.login_error_no_internet, viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun otherError_showsGenericMessage() {
        auth.error = IllegalStateException("App Check failed")

        signInWithValidInput()

        assertEquals(R.string.login_error_unknown, viewModel.uiState.value.message)
    }

    @Test
    fun forgotPassword_sendsResetMail_withoutNeedingPassword() {
        viewModel.onEmailChange("ann@example.com")

        viewModel.onForgotPassword()

        assertEquals("ann@example.com", auth.lastPasswordResetEmail)
        assertEquals(R.string.login_reset_mail_sent, viewModel.uiState.value.message)
        assertNull(viewModel.uiState.value.passwordError)
    }

    @Test
    fun forgotPassword_withInvalidEmail_showsEmailError_andSendsNothing() {
        viewModel.onForgotPassword()

        assertEquals(R.string.login_error_email_invalid, viewModel.uiState.value.emailError)
        assertNull(auth.lastPasswordResetEmail)
    }

    @Test
    fun forgotPassword_offline_showsNoInternetMessage() {
        auth.error = FirebaseNetworkException("offline")
        viewModel.onEmailChange("ann@example.com")

        viewModel.onForgotPassword()

        assertEquals(R.string.login_error_no_internet, viewModel.uiState.value.message)
    }

    @Test
    fun messageShown_clearsMessage() {
        auth.error = FirebaseNetworkException("offline")
        signInWithValidInput()

        viewModel.onMessageShown()

        assertNull(viewModel.uiState.value.message)
    }

    private fun signInWithValidInput() {
        viewModel.onEmailChange("ann@example.com")
        viewModel.onPasswordChange("secret1")
        viewModel.onSubmit()
    }
}
