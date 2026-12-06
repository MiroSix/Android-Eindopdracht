package be.vives.optijd.ui.screens.routedetail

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
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import be.vives.optijd.R
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.Station
import be.vives.optijd.domain.risk.DepartureRisk
import be.vives.optijd.domain.risk.Reliability
import be.vives.optijd.ui.components.DepartureRow
import be.vives.optijd.ui.components.ErrorView
import be.vives.optijd.ui.components.LoadingView
import be.vives.optijd.ui.components.MessageEffect
import be.vives.optijd.ui.components.OfflineBanner
import be.vives.optijd.ui.components.OpTijdIconButton
import be.vives.optijd.ui.components.OpTijdTopBar
import be.vives.optijd.ui.components.ReliabilityCard
import be.vives.optijd.ui.components.StateView
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

/** Stateful Route Detail screen (spec 04 screen 4): top bar with refresh and edit, Snackbar. */
@Composable
fun RouteDetailScreen(
    viewModel: RouteDetailViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onInsights: () -> Unit,
    onOpenDeparture: (Journey) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    MessageEffect(state.message, snackbarHostState, viewModel::onMessageShown)

    Scaffold(
        topBar = {
            OpTijdTopBar(
                title = state.route?.label.orEmpty(),
                onBack = onBack,
                actions = {
                    if (state.route != null) {
                        OpTijdIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            onClick = viewModel::refresh,
                            enabled = !state.isOffline && !state.isRefreshing,
                        )
                        OpTijdIconButton(
                            icon = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            onClick = onEdit,
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = OpTijdTheme.colors.background,
    ) { innerPadding ->
        RouteDetailContent(
            state = state,
            onInsights = onInsights,
            onOpenDeparture = onOpenDeparture,
            onRetry = viewModel::refresh,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

/**
 * Stateless Route Detail: Reliability (from Room) followed by the live Journeys, each with its
 * Transfer Risk on a transfer Route. Tapping a Journey opens its risk breakdown.
 */
@Composable
fun RouteDetailContent(
    state: RouteDetailUiState,
    onInsights: () -> Unit,
    onOpenDeparture: (Journey) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = OpTijdTheme.dimens
    val colors = OpTijdTheme.colors
    val typography = OpTijdTheme.typography

    Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (state.isOffline) OfflineBanner()
        when {
            state.isLoading -> LoadingView()
            state.notFound -> StateView(icon = Icons.Rounded.ErrorOutline, message = stringResource(R.string.error_route_not_found))
            else -> LazyColumn(
                modifier = Modifier.widthIn(max = dimens.contentMaxWidth).fillMaxWidth(),
                contentPadding = PaddingValues(dimens.spacingLg),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingSm),
            ) {
                item {
                    ReliabilityCard(
                        reliability = state.reliability,
                        observationCount = state.observationCount,
                        onInsights = onInsights,
                        modifier = Modifier.padding(bottom = dimens.spacingSm),
                    )
                }
                item {
                    Text(text = stringResource(R.string.departures_title), style = typography.heading, color = colors.text)
                }
                val departures = state.departures
                val showRisk = state.route?.isDirect == false
                when {
                    // Live data needs the network (ADR 0001): offline there is no list at all.
                    state.isOffline -> item {
                        StateView(icon = Icons.Rounded.CloudOff, message = stringResource(R.string.departures_offline))
                    }
                    departures == null && state.loadFailed -> item {
                        ErrorView(message = stringResource(R.string.error_departures), onRetry = onRetry)
                    }
                    departures == null -> item {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = colors.text)
                        }
                    }
                    departures.isEmpty() -> item {
                        Text(text = stringResource(R.string.departures_empty), style = typography.body, color = colors.textSecondary)
                    }
                    // No key: two Journeys can share their first train (different connecting trains).
                    else -> items(departures) { departure ->
                        DepartureRow(
                            journey = departure.journey,
                            showRisk = showRisk,
                            risk = departure.breakdown?.finalRisk,
                            // Identity, not equality: only this one row is the Safest Departure.
                            isSafest = departure === state.safest,
                            onClick = { onOpenDeparture(departure.journey) },
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteDetailContentPreview() {
    OpTijdTheme {
        RouteDetailContent(
            state = RouteDetailUiState(
                isLoading = false,
                route = Route(
                    1, "Naar het werk", Station("1", "Brugge", 0.0, 0.0), Station("2", "Antwerpen-Centraal", 0.0, 0.0),
                    null, setOf(DayOfWeek.MONDAY), LocalTime.of(7, 0), LocalTime.of(9, 0),
                ),
                reliability = Reliability(0.72, 2.4, 7, 0.04, 24),
                observationCount = 24,
                departures = listOf(
                    Journey("IC1832", Instant.parse("2026-12-04T06:42:00Z"), 3, "5", false, 3),
                    Journey("IC2034", Instant.parse("2026-12-04T07:12:00Z"), 0, "6", false, 0),
                    Journey("IC1834", Instant.parse("2026-12-04T07:42:00Z"), 0, null, true, 0),
                ).map { DepartureRisk(it, breakdown = null) },
            ),
            onInsights = {},
            onOpenDeparture = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteDetailContentOfflinePreview() {
    OpTijdTheme {
        RouteDetailContent(
            state = RouteDetailUiState(isLoading = false, isOffline = true, observationCount = 2),
            onInsights = {},
            onOpenDeparture = {},
            onRetry = {},
        )
    }
}
