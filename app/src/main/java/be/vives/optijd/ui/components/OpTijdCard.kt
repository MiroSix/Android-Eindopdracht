package be.vives.optijd.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * A flat card with a thin outline and no shadow. [highlighted] gives it the pink accent fill
 * (used for the Safest Departure) with black content. Children are stacked with an 8 dp gap.
 */
@Composable
fun OpTijdCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OpTijdTheme.colors
    val dimens = OpTijdTheme.dimens
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = dimens.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) colors.accentPink else colors.card,
            contentColor = if (highlighted) colors.onAccent else colors.text,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = dimens.none),
        border = BorderStroke(dimens.borderThin, colors.outline),
    ) {
        Column(
            modifier = Modifier.padding(dimens.spacingLg),
            verticalArrangement = Arrangement.spacedBy(dimens.spacingSm),
            content = content,
        )
    }
}

@Preview
@Composable
private fun OpTijdCardPreview() {
    OpTijdTheme {
        Column(
            modifier = Modifier.padding(OpTijdTheme.dimens.spacingLg),
            verticalArrangement = Arrangement.spacedBy(OpTijdTheme.dimens.spacingSm),
        ) {
            OpTijdCard {
                Text("Betrouwbaarheid", style = OpTijdTheme.typography.heading)
                Text("82% op tijd", style = OpTijdTheme.typography.body)
            }
            OpTijdCard(highlighted = true) {
                Text("Veiligste keuze", style = OpTijdTheme.typography.heading)
            }
        }
    }
}
