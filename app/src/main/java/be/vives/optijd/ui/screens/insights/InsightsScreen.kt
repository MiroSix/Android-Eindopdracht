package be.vives.optijd.ui.screens.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import be.vives.optijd.domain.risk.DepartureRisk
import be.vives.optijd.domain.risk.Reliability
import be.vives.optijd.ui.components.DepartureRow
import be.vives.optijd.ui.components.LoadingView
import be.vives.optijd.ui.components.OpTijdTopBar
import be.vives.optijd.ui.components.ReliabilityCard
import be.vives.optijd.ui.components.RiskCard
import be.vives.optijd.ui.components.RiskSteps
import be.vives.optijd.ui.components.previewBreakdown
import be.vives.optijd.ui.components.previewJourney
import be.vives.optijd.ui.components.StateView
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.DayOfWeek
import java.time.LocalTime

/** Stateful Insights screen (spec 04 screen 7). */
@Composable
fun InsightsScreen(viewModel: InsightsViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { OpTijdTopBar(title = stringResource(R.string.insights_title), onBack = onBack) },
        containerColor = OpTijdTheme.colors.background,
    ) { innerPadding ->
        InsightsContent(state = state, modifier = Modifier.padding(innerPadding))
    }
}

/**
 * Stateless Insights: the Route's label and Reliability; for a tapped Departure of a transfer Route
 * also its Transfer Risk step by step, and the Safest Departure when that is another one.
 */
@Composable
fun InsightsContent(state: InsightsUiState, modifier: Modifier = Modifier) {
    val dimens = OpTijdTheme.dimens
    when {
        state.isLoading -> LoadingView(modifier)
        state.notFound -> StateView(
            icon = Icons.Rounded.ErrorOutline,
            message = stringResource(R.string.error_route_not_found),
            modifier = modifier,
        )
        else -> Box(
            modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.widthIn(max = dimens.contentMaxWidth).fillMaxWidth().padding(dimens.spacingLg),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingLg),
            ) {
                Text(text = state.route?.label.orEmpty(), style = OpTijdTheme.typography.title, color = OpTijdTheme.colors.text)
                ReliabilityCard(reliability = state.reliability, observationCount = state.observationCount)
                val selected = state.selected
                val breakdown = selected?.breakdown
                when {
                    state.isLoadingDeparture -> CircularProgressIndicator(
                        color = OpTijdTheme.colors.text,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    state.departureUnavailable -> StateView(
                        icon = Icons.Rounded.CloudOff,
                        message = stringResource(R.string.insights_departure_unavailable),
                    )
                    selected != null && breakdown != null -> {
                        RiskCard(journey = selected.journey, finalRisk = breakdown.finalRisk)
                        RiskSteps(journey = selected.journey, breakdown = breakdown)
                    }
                }
                state.safest?.let { safest ->
                    DepartureRow(
                        journey = safest.journey,
                        showRisk = true,
                        risk = safest.breakdown?.finalRisk,
                        isSafest = true,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InsightsContentPreview() {
    OpTijdTheme {
        InsightsContent(
            state = InsightsUiState(
                isLoading = false,
                route = Route(
                    1, "Naar het werk", Station("1", "Brugge", 0.0, 0.0), Station("2", "Antwerpen-Centraal", 0.0, 0.0),
                    null, setOf(DayOfWeek.MONDAY), LocalTime.of(7, 0), LocalTime.of(9, 0),
                ),
                reliability = Reliability(0.72, 2.4, 7, 0.04, 24),
                observationCount = 24,
            ),
        )
    }
}

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun InsightsContentRiskPreview() {
    OpTijdTheme {
        InsightsContent(
            state = InsightsUiState(
                isLoading = false,
                route = Route(
                    1, "Naar het werk", Station("1", "Brugge", 0.0, 0.0), Station("2", "Antwerpen-Centraal", 0.0, 0.0),
                    Station("3", "Gent-Sint-Pieters", 0.0, 0.0), setOf(DayOfWeek.MONDAY), LocalTime.of(7, 0), LocalTime.of(9, 0),
                ),
                reliability = Reliability(0.72, 2.4, 7, 0.04, 24),
                observationCount = 24,
                selected = DepartureRisk(previewJourney, previewBreakdown),
                safest = DepartureRisk(
                    previewJourney.copy(vehicleId = "IC2034", departureDelay = 0),
                    previewBreakdown.copy(finalRisk = 0.06),
                ),
            ),
        )
    }
}
