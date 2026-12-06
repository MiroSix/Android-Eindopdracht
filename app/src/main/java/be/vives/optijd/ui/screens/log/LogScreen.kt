package be.vives.optijd.ui.screens.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import be.vives.optijd.R
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.Station
import be.vives.optijd.domain.model.TripObservation
import be.vives.optijd.ui.components.LoadingView
import be.vives.optijd.ui.components.OpTijdChip
import be.vives.optijd.ui.components.OpTijdFab
import be.vives.optijd.ui.components.OpTijdTopBar
import be.vives.optijd.ui.components.StateView
import be.vives.optijd.ui.components.TripObservationRow
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

/** Stateful Log screen (spec 04 screen 5) with the "+ Rit" button. */
@Composable
fun LogScreen(viewModel: LogViewModel, onAdd: () -> Unit, onOpenObservation: (Long) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { OpTijdTopBar(title = stringResource(R.string.log_title)) },
        floatingActionButton = { OpTijdFab(text = stringResource(R.string.log_add), onClick = onAdd) },
        containerColor = OpTijdTheme.colors.background,
    ) { innerPadding ->
        LogContent(
            state = state,
            onFilterChange = viewModel::onFilterChange,
            onOpenObservation = onOpenObservation,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

/** Stateless Log: Route filter chips and the Trip Observations, newest first. */
@Composable
fun LogContent(
    state: LogUiState,
    onFilterChange: (Long?) -> Unit,
    onOpenObservation: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = OpTijdTheme.dimens
    if (state.isLoading) {
        LoadingView(modifier)
        return
    }
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (state.routes.isNotEmpty()) {
            // Scrolls sideways when there are more Routes than fit on one line.
            LazyRow(
                modifier = Modifier.widthIn(max = dimens.contentMaxWidth).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = dimens.spacingLg, vertical = dimens.spacingSm),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacingSm),
            ) {
                item {
                    OpTijdChip(
                        text = stringResource(R.string.log_filter_all),
                        selected = state.selectedRouteId == null,
                        onClick = { onFilterChange(null) },
                    )
                }
                items(state.routes, key = { it.id }) { route ->
                    OpTijdChip(
                        text = route.label,
                        selected = state.selectedRouteId == route.id,
                        onClick = { onFilterChange(route.id) },
                    )
                }
            }
        }
        if (state.entries.isEmpty()) {
            StateView(icon = Icons.Rounded.History, message = stringResource(R.string.log_empty))
        } else {
            LazyColumn(
                modifier = Modifier.widthIn(max = dimens.contentMaxWidth).fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = dimens.spacingLg,
                    end = dimens.spacingLg,
                    top = dimens.spacingSm,
                    bottom = dimens.fabClearance,
                ),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingSm),
            ) {
                items(state.entries, key = { it.observation.id }) { entry ->
                    TripObservationRow(
                        observation = entry.observation,
                        routeLabel = entry.routeLabel,
                        isDirectRoute = entry.isDirectRoute,
                        onClick = { onOpenObservation(entry.observation.id) },
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LogContentPreview() {
    val brugge = Station("1", "Brugge", 0.0, 0.0)
    val gent = Station("2", "Gent-Sint-Pieters", 0.0, 0.0)
    val route = Route(1, "Naar het werk", brugge, gent, null, setOf(DayOfWeek.MONDAY), LocalTime.of(7, 0), LocalTime.of(9, 0))
    val observation = TripObservation(
        id = 1, routeId = 1, vehicleId = "IC1832", scheduledDeparture = Instant.parse("2026-12-01T06:42:00Z"),
        departureDelay = 0, arrivalDelay = 4, connectingDepartureDelay = null, transferTime = null,
        missedTransfer = false, cancelled = false, platform = "3", temperature = null, precipitation = null,
        windGusts = null, recordedAt = Instant.EPOCH, isManual = false,
    )
    OpTijdTheme {
        LogContent(
            state = LogUiState(
                isLoading = false,
                routes = listOf(route),
                entries = listOf(
                    LogEntry(observation, "Naar het werk", isDirectRoute = true),
                    LogEntry(observation.copy(id = 2, cancelled = true, isManual = true), "Naar het werk", isDirectRoute = true),
                ),
            ),
            onFilterChange = {},
            onOpenObservation = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LogContentEmptyPreview() {
    OpTijdTheme {
        LogContent(state = LogUiState(isLoading = false), onFilterChange = {}, onOpenObservation = {})
    }
}
