package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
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
 * transfer Route, and on the right the departure delay ("+3'") or "Afgeschaft". With [showRisk]
 * (transfer Routes) a [RiskChip] shows [risk] ("?" when null). [isSafest] highlights the row in
 * pink with the label "Veiligste keuze", so the highlight is never colour only. Without [onClick]
 * the row is not tappable.
 */
@Composable
fun DepartureRow(
    journey: Journey,
    modifier: Modifier = Modifier,
    showRisk: Boolean = false,
    risk: Double? = null,
    isSafest: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val train = journey.platform?.let { stringResource(R.string.departure_train_platform, journey.vehicleId, it) }
        ?: journey.vehicleId
    val connecting = journey.connectingDeparture?.let { departure ->
        stringResource(R.string.departure_transfer, formatTime(departure), journey.connectingVehicleId.orEmpty())
    }
    val safestLabel = if (isSafest) stringResource(R.string.safest_departure) else null
    ListRow(
        title = formatTime(journey.scheduledDeparture),
        subtitle = listOfNotNull(safestLabel, train, connecting).joinToString("\n"),
        onClick = onClick,
        highlighted = isSafest,
        trailing = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(OpTijdTheme.dimens.spacingXs)) {
                DepartureStatus(journey, onPink = isSafest)
                if (showRisk) RiskChip(risk)
            }
        },
        modifier = modifier,
    )
}

/**
 * Delay in red/green text, or "Afgeschaft" when either train is cancelled; always text, never colour
 * only. [onPink]: black text, because red and green only have enough contrast on the normal fills.
 */
@Composable
private fun DepartureStatus(journey: Journey, onPink: Boolean) {
    val colors = OpTijdTheme.colors
    val typography = OpTijdTheme.typography
    if (journey.cancelled || journey.connectingCancelled) {
        Text(text = stringResource(R.string.cancelled), style = typography.label, color = if (onPink) colors.onAccent else colors.negative)
    } else {
        Text(
            text = delayText(journey.departureDelay),
            style = typography.bodyBold,
            color = when {
                onPink -> colors.onAccent
                journey.departureDelay > 0 -> colors.negative
                else -> colors.positive
            },
        )
    }
}

@Preview
@Composable
private fun DepartureRowPreview() {
    val journey = Journey(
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
    )
    OpTijdTheme {
        Column(
            modifier = Modifier.padding(OpTijdTheme.dimens.spacingLg),
            verticalArrangement = Arrangement.spacedBy(OpTijdTheme.dimens.spacingSm),
        ) {
            DepartureRow(journey = journey, showRisk = true, risk = 0.6, onClick = {})
            DepartureRow(journey = journey.copy(departureDelay = 0), showRisk = true, risk = 0.06, isSafest = true, onClick = {})
        }
    }
}
