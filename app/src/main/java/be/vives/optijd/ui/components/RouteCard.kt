package be.vives.optijd.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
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
    ListRow(
        title = route.label,
        subtitle = stations + "\n" + stringResource(R.string.two_parts, days, window),
        onClick = onClick,
        leadingIcon = Icons.Rounded.Train,
        trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null) },
        modifier = modifier,
    )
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
