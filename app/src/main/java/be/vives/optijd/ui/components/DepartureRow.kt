package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.R
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.Instant

/**
 * One live Journey on Route Detail: departure time, Train, platform, the connecting train for a
 * transfer Route, and on the right the departure delay ("+3'") or "Afgeschaft". Without [onClick]
 * the row is not tappable.
 */
@Composable
fun DepartureRow(journey: Journey, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val train = journey.platform?.let { stringResource(R.string.departure_train_platform, journey.vehicleId, it) }
        ?: journey.vehicleId
    val connecting = journey.connectingDeparture?.let { departure ->
        stringResource(R.string.departure_transfer, formatTime(departure), journey.connectingVehicleId.orEmpty())
    }
    ListRow(
        title = formatTime(journey.scheduledDeparture),
        subtitle = if (connecting == null) train else train + "\n" + connecting,
        onClick = onClick,
        trailing = { DepartureStatus(journey) },
        modifier = modifier,
    )
}

/** Delay in red/green text, or "Afgeschaft" when either train is cancelled; always text, never colour only. */
@Composable
private fun DepartureStatus(journey: Journey) {
    val colors = OpTijdTheme.colors
    val typography = OpTijdTheme.typography
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(OpTijdTheme.dimens.spacingXs)) {
        if (journey.cancelled || journey.connectingCancelled) {
            Text(text = stringResource(R.string.cancelled), style = typography.label, color = colors.negative)
        } else {
            Text(
                text = delayText(journey.departureDelay),
                style = typography.bodyBold,
                color = if (journey.departureDelay > 0) colors.negative else colors.positive,
            )
        }
    }
}

@Preview
@Composable
private fun DepartureRowPreview() {
    OpTijdTheme {
        DepartureRow(
            journey = Journey(
                vehicleId = "IC1832",
                scheduledDeparture = Instant.parse("2026-12-04T06:42:00Z"),
                departureDelay = 3,
                platform = "5",
                cancelled = false,
                arrivalDelay = 3,
                arrivalAtTransfer = Instant.parse("2026-12-04T07:05:00Z"),
                connectingVehicleId = "IC2034",
                connectingDeparture = Instant.parse("2026-12-04T07:11:00Z"),
                connectingDepartureDelay = 0,
            ),
            onClick = {},
        )
    }
}
