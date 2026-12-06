package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import be.vives.optijd.R
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.ui.theme.OnPastel
import be.vives.optijd.ui.theme.OpTijdTheme
import be.vives.optijd.ui.theme.SafestPink
import be.vives.optijd.ui.theme.positiveColor
import java.time.Instant

/**
 * One live Journey on Route Detail: departure time, Train, platform, the connecting train for a
 * transfer Route, and on the right the departure delay ("+3'") or "Afgeschaft". With [showRisk]
 * (transfer Routes) a [RiskChip] shows [risk] ("?" when null). [isSafest] highlights the row in
 * pink with the label "Veiligste keuze", so the highlight is never colour only. Without [onClick]
 * (Direct Route: no breakdown to open) the row is not tappable.
 */
@Composable
fun DepartureRow(
    journey: Journey,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showRisk: Boolean = false,
    risk: Double? = null,
    isSafest: Boolean = false,
) {
    val train = journey.platform?.let { stringResource(R.string.departure_train_platform, journey.vehicleId, it) }
        ?: journey.vehicleId
    val connecting = journey.connectingDeparture?.let { departure ->
        stringResource(R.string.departure_transfer, formatTime(departure), journey.connectingVehicleId.orEmpty())
    }
    val safestLabel = if (isSafest) stringResource(R.string.safest_departure) else null
    val colors = if (isSafest) {
        CardDefaults.cardColors(
            containerColor = SafestPink,
            contentColor = OnPastel,
        )
    } else {
        CardDefaults.cardColors()
    }
    val content: @Composable ColumnScope.() -> Unit = {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = formatTime(journey.scheduledDeparture), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = listOfNotNull(safestLabel, train, connecting).joinToString("\n"),
                    style = MaterialTheme.typography.bodySmall,
                    // On the pink fill all text stays black, for enough contrast.
                    color = if (isSafest) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DepartureStatus(journey, onPink = isSafest)
                if (showRisk) RiskChip(risk)
            }
        }
    }
    // Card has a clickable and a non-clickable overload; only the first gets a ripple and a click role.
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), colors = colors, content = content)
    } else {
        Card(modifier = modifier.fillMaxWidth(), colors = colors, content = content)
    }
}

/**
 * Delay in red/green text, or "Afgeschaft" when either train is cancelled; always text, never colour
 * only. [onPink]: black text, because red and green only have enough contrast on the normal fills.
 */
@Composable
private fun DepartureStatus(journey: Journey, onPink: Boolean) {
    val cancelled = journey.cancelled || journey.connectingCancelled
    Text(
        text = if (cancelled) stringResource(R.string.cancelled) else delayText(journey.departureDelay),
        style = MaterialTheme.typography.titleMedium,
        color = when {
            onPink -> Color.Unspecified
            cancelled || journey.departureDelay > 0 -> MaterialTheme.colorScheme.error
            else -> positiveColor
        },
    )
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
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DepartureRow(journey = journey, showRisk = true, risk = 0.6, onClick = {})
            DepartureRow(journey = journey.copy(departureDelay = 0), showRisk = true, risk = 0.06, isSafest = true, onClick = {})
        }
    }
}
