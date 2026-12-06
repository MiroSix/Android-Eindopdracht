package be.vives.optijd.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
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
import be.vives.optijd.ui.navigation.Insights
import be.vives.optijd.ui.navigation.Log
import be.vives.optijd.ui.navigation.Login
import be.vives.optijd.ui.navigation.OpTijdBottomBar
import be.vives.optijd.ui.navigation.RouteDetail
import be.vives.optijd.ui.navigation.RouteEditor
import be.vives.optijd.ui.navigation.Routes
import be.vives.optijd.ui.navigation.Settings
import be.vives.optijd.ui.navigation.TripObservationEditor
import be.vives.optijd.ui.screens.insights.InsightsScreen
import be.vives.optijd.ui.screens.insights.InsightsViewModel
import be.vives.optijd.ui.screens.log.LogScreen
import be.vives.optijd.ui.screens.log.LogViewModel
import be.vives.optijd.ui.screens.login.LoginScreen
import be.vives.optijd.ui.screens.login.LoginViewModel
import be.vives.optijd.ui.screens.observationeditor.TripObservationEditorScreen
import be.vives.optijd.ui.screens.observationeditor.TripObservationEditorViewModel
import be.vives.optijd.ui.screens.routedetail.RouteDetailScreen
import be.vives.optijd.ui.screens.routedetail.RouteDetailViewModel
import be.vives.optijd.ui.screens.routeeditor.RouteEditorScreen
import be.vives.optijd.ui.screens.routeeditor.RouteEditorViewModel
import be.vives.optijd.ui.screens.routes.RoutesScreen
import be.vives.optijd.ui.screens.routes.RoutesViewModel
import be.vives.optijd.ui.screens.settings.SettingsScreen
import be.vives.optijd.ui.screens.settings.SettingsViewModel
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * Root of the UI: the auth gate, the single Navigation 3 back stack and the bottom bar (spec 04).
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

    // The signed-in user; the ViewModels get it through their factory to scope all data (spec 05).
    var userId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(authRepository) {
        authRepository.currentUserId.collect { id ->
            userId = id
            when {
                id == null -> backStack.resetTo(Login)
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

    // Outside Login there is always a user; the empty string only avoids a crash in the one frame
    // between sign-out and the switch to Login (it matches no data).
    val uid = userId.orEmpty()

    // The bar shows on the tab roots and on the screens you reach by browsing the Routes tab.
    val selectedTab: NavKey? = when (backStack.lastOrNull()) {
        Routes, is RouteDetail, is Insights -> Routes
        Log -> Log
        Settings -> Settings
        else -> null
    }

    Scaffold(
        bottomBar = {
            if (selectedTab != null) {
                OpTijdBottomBar(selectedTab = selectedTab, onTabSelected = { backStack.resetTo(it) })
            }
        },
        // Each screen has its own Scaffold that handles the system bars itself.
        contentWindowInsets = WindowInsets(0),
        containerColor = OpTijdTheme.colors.background,
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            // Consumed, so the screens do not add the navigation bar inset under the bottom bar again.
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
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
                    RoutesScreen(
                        viewModel = viewModel(factory = RoutesViewModel.factory(uid)),
                        onAddRoute = { backStack.add(RouteEditor()) },
                        onOpenRoute = { backStack.add(RouteDetail(it)) },
                    )
                }
                entry<RouteEditor> { key ->
                    RouteEditorScreen(
                        viewModel = viewModel(factory = RouteEditorViewModel.factory(key.routeId, uid)),
                        onBack = { backStack.removeLastOrNull() },
                        onSaved = { backStack.removeLastOrNull() },
                        // Route Detail of a deleted Route has nothing left to show.
                        onDeleted = { backStack.resetTo(Routes) },
                    )
                }
                entry<RouteDetail> { key ->
                    RouteDetailScreen(
                        viewModel = viewModel(factory = RouteDetailViewModel.factory(key.routeId, uid)),
                        onBack = { backStack.removeLastOrNull() },
                        onEdit = { backStack.add(RouteEditor(key.routeId)) },
                        onInsights = { backStack.add(Insights(key.routeId)) },
                        onOpenDeparture = { journey ->
                            backStack.add(Insights(key.routeId, journey.vehicleId, journey.scheduledDeparture.toEpochMilli()))
                        },
                    )
                }
                entry<Insights> { key ->
                    InsightsScreen(
                        viewModel = viewModel(
                            factory = InsightsViewModel.factory(key.routeId, uid, key.vehicleId, key.scheduledDeparture),
                        ),
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Log> {
                    LogScreen(
                        viewModel = viewModel(factory = LogViewModel.factory(uid)),
                        onAdd = { backStack.add(TripObservationEditor()) },
                        onOpenObservation = { backStack.add(TripObservationEditor(observationId = it)) },
                    )
                }
                entry<TripObservationEditor> { key ->
                    TripObservationEditorScreen(
                        viewModel = viewModel(
                            factory = TripObservationEditorViewModel.factory(key.observationId, key.routeId, uid),
                        ),
                        onBack = { backStack.removeLastOrNull() },
                        onClose = { backStack.removeLastOrNull() },
                    )
                }
                entry<Settings> {
                    SettingsScreen(viewModel = viewModel(factory = SettingsViewModel.Factory))
                }
            },
        )
    }
}

/** Replaces the whole back stack by [key]. Clear and add happen in one frame, so it is never shown empty. */
private fun NavBackStack<NavKey>.resetTo(key: NavKey) {
    if (size == 1 && first() == key) return
    clear()
    add(key)
}
