package be.vives.optijd.ui.screens.routes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import be.vives.optijd.R
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.Station
import be.vives.optijd.ui.components.LoadingView
import be.vives.optijd.ui.components.MessageEffect
import be.vives.optijd.ui.components.OfflineBanner
import be.vives.optijd.ui.components.RouteCard
import be.vives.optijd.ui.components.StateView
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.DayOfWeek
import java.time.LocalTime

/** Stateful My Routes screen (spec 04 screen 2): top bar with logout, "+ Traject" button and Snackbar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutesScreen(viewModel: RoutesViewModel, onAddRoute: () -> Unit, onOpenRoute: (Long) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    MessageEffect(state.message, snackbarHostState, viewModel::onMessageShown)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.routes_title)) },
                actions = {
                    IconButton(onClick = viewModel::onSignOut) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = stringResource(R.string.action_sign_out))
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddRoute,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.routes_add)) },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        RoutesContent(state = state, onOpenRoute = onOpenRoute, modifier = Modifier.padding(innerPadding))
    }
}

/** Stateless list of the user's Routes, or an empty state. */
@Composable
fun RoutesContent(state: RoutesUiState, onOpenRoute: (Long) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (state.isOffline) OfflineBanner()
        when {
            state.isLoading -> LoadingView()
            state.routes.isEmpty() -> StateView(icon = Icons.Rounded.Train, message = stringResource(R.string.routes_empty))
            // Centred at 600 dp on tablets; the bottom padding keeps the last card clear of the FAB.
            else -> LazyColumn(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.routes, key = { it.id }) { route ->
                    RouteCard(route = route, onClick = { onOpenRoute(route.id) })
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RoutesContentPreview() {
    val brugge = Station("1", "Brugge", 0.0, 0.0)
    val gent = Station("2", "Gent-Sint-Pieters", 0.0, 0.0)
    val antwerpen = Station("3", "Antwerpen-Centraal", 0.0, 0.0)
    OpTijdTheme {
        RoutesContent(
            state = RoutesUiState(
                isLoading = false,
                routes = listOf(
                    Route(1, "Naar het werk", brugge, antwerpen, gent, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY), LocalTime.of(7, 0), LocalTime.of(9, 0)),
                    Route(2, "Naar huis", antwerpen, brugge, null, setOf(DayOfWeek.FRIDAY), LocalTime.of(16, 30), LocalTime.of(18, 0)),
                ),
            ),
            onOpenRoute = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RoutesContentEmptyOfflinePreview() {
    OpTijdTheme {
        RoutesContent(state = RoutesUiState(isLoading = false, isOffline = true), onOpenRoute = {})
    }
}
