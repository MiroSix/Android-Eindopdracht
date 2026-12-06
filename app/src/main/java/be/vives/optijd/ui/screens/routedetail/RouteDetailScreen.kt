package be.vives.optijd.ui.screens.routedetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
import be.vives.optijd.ui.components.ReliabilityCard
import be.vives.optijd.ui.components.RiskCard
import be.vives.optijd.ui.components.RiskChip
import be.vives.optijd.ui.components.RiskSteps
import be.vives.optijd.ui.components.StateView
import be.vives.optijd.ui.components.formatTime
import be.vives.optijd.ui.components.previewBreakdown
import be.vives.optijd.ui.components.previewJourney
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

/** Stateful Route Detail screen (spec 04 screen 4): top bar with refresh and edit, Snackbar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteDetailScreen(viewModel: RouteDetailViewModel, onBack: () -> Unit, onEdit: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    MessageEffect(state.message, snackbarHostState, viewModel::onMessageShown)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.route?.label.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (state.route != null) {
                        IconButton(onClick = viewModel::refresh, enabled = !state.isOffline && !state.isRefreshing) {
                            Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.action_refresh))
                        }
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.action_edit))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        RouteDetailContent(
            state = state,
            onDepartureClick = viewModel::onDepartureClick,
            onDismissDeparture = viewModel::onDismissDeparture,
            onRetry = viewModel::refresh,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

/**
 * Stateless Route Detail: Reliability (from Room) followed by the live Journeys, each with its
 * Transfer Risk on a transfer Route. Tapping a Journey opens its risk breakdown in a dialog.
 */
@Composable
fun RouteDetailContent(
    state: RouteDetailUiState,
    onDepartureClick: (DepartureRisk) -> Unit,
    onDismissDeparture: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (state.isOffline) OfflineBanner()
        when {
            state.isLoading -> LoadingView()
            state.notFound -> StateView(icon = Icons.Rounded.ErrorOutline, message = stringResource(R.string.error_route_not_found))
            else -> LazyColumn(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    ReliabilityCard(
                        reliability = state.reliability,
                        observationCount = state.observationCount,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                item {
                    Text(text = stringResource(R.string.departures_title), style = MaterialTheme.typography.titleLarge)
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
                            CircularProgressIndicator()
                        }
                    }
                    departures.isEmpty() -> item {
                        Text(
                            text = stringResource(R.string.departures_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    // No key: two Journeys can share their first train (different connecting trains).
                    else -> items(departures) { departure ->
                        DepartureRow(
                            journey = departure.journey,
                            showRisk = showRisk,
                            risk = departure.breakdown?.finalRisk,
                            // Identity, not equality: only this one row is the Safest Departure.
                            isSafest = departure === state.safest,
                            // Only a transfer Route has a breakdown to open.
                            onClick = if (showRisk) ({ onDepartureClick(departure) }) else null,
                        )
                    }
                }
            }
        }
    }
    state.selected?.let { selected ->
        DepartureRiskDialog(
            selected = selected,
            // Only point to the Safest Departure when it is another one.
            safest = state.safest?.takeIf { it !== selected },
            onDismiss = onDismissDeparture,
        )
    }
}

/**
 * The risk breakdown of one Departure (spec 03): the final Transfer Risk, the four steps, and the
 * Safest Departure when that is another Departure.
 */
@Composable
private fun DepartureRiskDialog(selected: DepartureRisk, safest: DepartureRisk?, onDismiss: () -> Unit) {
    val breakdown = selected.breakdown ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        // The background colour, so the grey cards inside stand out.
        containerColor = MaterialTheme.colorScheme.surface,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
        text = {
            // The steps are longer than a small screen, so the dialog content scrolls.
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RiskCard(journey = selected.journey, finalRisk = breakdown.finalRisk)
                RiskSteps(journey = selected.journey, breakdown = breakdown)
                if (safest != null) {
                    Text(text = stringResource(R.string.safest_departure), style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.two_parts, formatTime(safest.journey.scheduledDeparture), safest.journey.vehicleId),
                            modifier = Modifier.weight(1f),
                        )
                        RiskChip(safest.breakdown?.finalRisk)
                    }
                }
            }
        },
    )
}

private val previewRoute = Route(
    1, "Naar het werk", Station("1", "Brugge", 0.0, 0.0), Station("2", "Antwerpen-Centraal", 0.0, 0.0),
    null, setOf(DayOfWeek.MONDAY), LocalTime.of(7, 0), LocalTime.of(9, 0),
)

@Preview(showBackground = true)
@Composable
private fun RouteDetailContentPreview() {
    OpTijdTheme {
        RouteDetailContent(
            state = RouteDetailUiState(
                isLoading = false,
                route = previewRoute,
                reliability = Reliability(0.72, 2.4, 7, 0.04, 24),
                observationCount = 24,
                departures = listOf(
                    Journey("IC1832", Instant.parse("2026-12-04T06:42:00Z"), 3, "5", false, 3),
                    Journey("IC2034", Instant.parse("2026-12-04T07:12:00Z"), 0, "6", false, 0),
                    Journey("IC1834", Instant.parse("2026-12-04T07:42:00Z"), 0, null, true, 0),
                ).map { DepartureRisk(it, breakdown = null) },
            ),
            onDepartureClick = {},
            onDismissDeparture = {},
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
            onDepartureClick = {},
            onDismissDeparture = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun DepartureRiskDialogPreview() {
    OpTijdTheme {
        DepartureRiskDialog(
            selected = DepartureRisk(previewJourney, previewBreakdown),
            safest = DepartureRisk(
                previewJourney.copy(vehicleId = "IC2034", departureDelay = 0),
                previewBreakdown.copy(finalRisk = 0.06),
            ),
            onDismiss = {},
        )
    }
}
