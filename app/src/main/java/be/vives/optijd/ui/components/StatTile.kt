package be.vives.optijd.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.ui.theme.OpTijdTheme
import be.vives.optijd.ui.theme.offsetShadow

/**
 * A key figure (e.g. "% op tijd" in ReliabilityCard, the final risk in RiskCard): label, big value
 * in the display font and an optional hint, on a tile with a thick outline and offset shadow.
 * [warning] gives it the yellow fill (e.g. "too little data"). [compact] uses a smaller value
 * font, for rows of three tiles. TalkBack reads the tile as one item.
 */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    warning: Boolean = false,
    compact: Boolean = false,
) {
    val colors = OpTijdTheme.colors
    val dimens = OpTijdTheme.dimens
    val typography = OpTijdTheme.typography
    val shape = dimens.cardShape
    val fill = if (warning) colors.accentYellow else colors.card
    val mainText = if (warning) colors.onAccent else colors.text
    val secondaryText = if (warning) colors.onAccent else colors.textSecondary

    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .offsetShadow(shape, colors.outline)
            .background(fill, shape)
            .border(dimens.borderThick, colors.outline, shape)
            .padding(dimens.spacingMd),
        verticalArrangement = Arrangement.spacedBy(dimens.spacingXs),
    ) {
        Text(text = label, style = typography.label, color = secondaryText)
        Text(text = value, style = if (compact) typography.heading else typography.display, color = mainText)
        if (hint != null) {
            Text(text = hint, style = typography.caption, color = secondaryText)
        }
    }
}

@Preview
@Composable
private fun StatTilePreview() {
    OpTijdTheme {
        Row(
            modifier = Modifier.padding(OpTijdTheme.dimens.spacingLg),
            horizontalArrangement = Arrangement.spacedBy(OpTijdTheme.dimens.spacingMd),
        ) {
            StatTile(label = "Op tijd", value = "82%", modifier = Modifier.weight(1f), compact = true)
            StatTile(label = "Gem.", value = "+2'", modifier = Modifier.weight(1f), compact = true)
            StatTile(label = "Ritten", value = "3", modifier = Modifier.weight(1f), compact = true, warning = true)
        }
    }
}
