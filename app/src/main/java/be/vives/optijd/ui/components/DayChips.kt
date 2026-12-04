package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.DayOfWeek

/** Seven filter chips (Ma … Zo) to choose the travel days of a Route. */
@Composable
fun DayChips(selected: Set<DayOfWeek>, onToggle: (DayOfWeek) -> Unit, modifier: Modifier = Modifier) {
    val dimens = OpTijdTheme.dimens
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(dimens.spacingSm),
        verticalArrangement = Arrangement.spacedBy(dimens.spacingSm),
    ) {
        DayOfWeek.entries.forEach { day ->
            // FilterChip announces itself as a selectable checkbox with its state (spec 08).
            OpTijdChip(text = dayName(day), selected = day in selected, onClick = { onToggle(day) })
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DayChipsPreview() {
    OpTijdTheme {
        DayChips(selected = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), onToggle = {})
    }
}
