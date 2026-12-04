package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.R
import be.vives.optijd.domain.model.TripObservation
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.Instant

/**
 * One Trip Observation in the Log: date and time, Route and Train, for a transfer Route whether
 * the Transfer was made (✓/✗), and on the right the arrival delay or "Afgeschaft" and an icon
 * when the observation was entered by hand.
 */
@Composable
fun TripObservationRow(
    observation: TripObservation,
    routeLabel: String,
    isDirectRoute: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val routeAndTrain = stringResource(R.string.two_parts, routeLabel, observation.vehicleId)
    val transfer = when {
        isDirectRoute -> null
        observation.missedTransfer -> stringResource(R.string.log_transfer_missed)
        else -> stringResource(R.string.log_transfer_made)
    }
    ListRow(
        title = stringResource(
            R.string.two_parts,
            formatDate(observation.scheduledDeparture),
            formatTime(observation.scheduledDeparture),
        ),
        subtitle = if (transfer == null) routeAndTrain else routeAndTrain + "\n" + transfer,
        onClick = onClick,
        trailing = { ObservationStatus(observation) },
        modifier = modifier,
    )
}

@Composable
private fun ObservationStatus(observation: TripObservation) {
    val colors = OpTijdTheme.colors
    val typography = OpTijdTheme.typography
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(OpTijdTheme.dimens.spacingXs)) {
        if (observation.cancelled) {
            Text(text = stringResource(R.string.cancelled), style = typography.label, color = colors.negative)
        } else {
            Text(
                text = delayText(observation.arrivalDelay),
                style = typography.bodyBold,
                color = if (observation.arrivalDelay > 0) colors.negative else colors.positive,
            )
        }
        if (observation.isManual) {
            Icon(
                imageVector = Icons.Rounded.EditNote,
                contentDescription = stringResource(R.string.log_manual),
                tint = colors.textSecondary,
                modifier = Modifier.size(OpTijdTheme.dimens.iconSize),
            )
        }
    }
}

@Preview
@Composable
private fun TripObservationRowPreview() {
    OpTijdTheme {
        TripObservationRow(
            observation = TripObservation(
                routeId = 1,
                vehicleId = "IC1832",
                scheduledDeparture = Instant.parse("2026-12-01T06:42:00Z"),
                departureDelay = 2,
                arrivalDelay = 5,
                connectingDepartureDelay = 0,
                transferTime = 6,
                missedTransfer = true,
                cancelled = false,
                platform = "3",
                temperature = null,
                precipitation = null,
                windGusts = null,
                recordedAt = Instant.EPOCH,
                isManual = true,
            ),
            routeLabel = "Naar het werk",
            isDirectRoute = false,
            onClick = {},
        )
    }
}
