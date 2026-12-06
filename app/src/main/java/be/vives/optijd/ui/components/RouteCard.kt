package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import be.vives.optijd.R
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.Station
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.DayOfWeek
import java.time.LocalTime

/** One Route in the My Routes list: label, "Van → Naar (via X)", travel days and Departure Window. */
@Composable
fun RouteCard(route: Route, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val stations = if (route.transfer == null) {
        stringResource(R.string.route_from_to, route.from.name, route.to.name)
    } else {
        stringResource(R.string.route_from_to_via, route.from.name, route.to.name, route.transfer.name)
    }
    val days = DayOfWeek.entries.filter { it in route.travelDays }.map { dayName(it) }.joinToString(", ")
    val window = stringResource(R.string.time_range, formatTime(route.windowStart), formatTime(route.windowEnd))
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Train, contentDescription = null)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = route.label, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stations + "\n" + stringResource(R.string.two_parts, days, window),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Preview
@Composable
private fun RouteCardPreview() {
    OpTijdTheme {
        RouteCard(
            route = Route(
                label = "Naar het werk",
                from = Station("1", "Brugge", 0.0, 0.0),
                to = Station("2", "Antwerpen-Centraal", 0.0, 0.0),
                transfer = Station("3", "Gent-Sint-Pieters", 0.0, 0.0),
                travelDays = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
                windowStart = LocalTime.of(7, 0),
                windowEnd = LocalTime.of(9, 0),
            ),
            onClick = {},
        )
    }
}
