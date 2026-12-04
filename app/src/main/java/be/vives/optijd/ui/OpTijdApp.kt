package be.vives.optijd.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import be.vives.optijd.data.auth.AuthRepository
import be.vives.optijd.ui.navigation.Login
import be.vives.optijd.ui.navigation.Routes
import be.vives.optijd.ui.screens.login.LoginScreen
import be.vives.optijd.ui.screens.login.LoginViewModel
import be.vives.optijd.ui.screens.routes.RoutesScreen
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * Root of the UI: the auth gate and the single Navigation 3 back stack (spec 04).
 *
 * Auth gate: when nobody is signed in the back stack becomes [Login]; when someone signs in
 * from Login it becomes [Routes]. Screens never navigate to or from Login themselves.
 */
@Composable
fun OpTijdApp(authRepository: AuthRepository) {
    val backStack = rememberNavBackStack(Login)

    // False until Firebase reported the first auth state. Until then nothing is drawn, so a
    // returning user does not see Login flash by before Routes.
    var authStateKnown by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(authRepository) {
        authRepository.currentUserId.collect { userId ->
            when {
                userId == null -> backStack.resetTo(Login)
                // Only leave Login; a restored back stack (rotation, process death) is kept as is.
                backStack.lastOrNull() == Login -> backStack.resetTo(Routes)
            }
            authStateKnown = true
        }
    }

    if (!authStateKnown) {
        Box(Modifier.fillMaxSize().background(OpTijdTheme.colors.background))
        return
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        // Saveable state + a ViewModelStore per entry, so each screen gets its own ViewModel.
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Login> {
                LoginScreen(viewModel = viewModel(factory = LoginViewModel.Factory))
            }
            entry<Routes> {
                RoutesScreen(email = authRepository.currentEmail, onSignOut = authRepository::signOut)
            }
        },
    )
}

/** Replaces the whole back stack by [key]. Clear and add happen in one frame, so it is never shown empty. */
private fun NavBackStack<NavKey>.resetTo(key: NavKey) {
    if (size == 1 && first() == key) return
    clear()
    add(key)
}
