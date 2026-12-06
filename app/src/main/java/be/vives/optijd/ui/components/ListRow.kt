package be.vives.optijd.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * The base of every list row (RouteCard, DepartureRow, TripObservationRow): a card-like row with
 * an optional leading icon, a title and subtitle, and an optional [trailing] element such as a
 * risk chip or chevron. When [onClick] is set, the fill turns to the background colour while
 * pressed. [highlighted] gives the pink accent fill of the Safest Departure.
 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    highlighted: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = OpTijdTheme.colors
    val dimens = OpTijdTheme.dimens
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    // On the pink fill all text is black; when pressed the row is back on the normal colours.
    val onPink = highlighted && !pressed
    val cardColors = CardDefaults.cardColors(
        containerColor = when {
            pressed -> colors.background
            highlighted -> colors.accentPink
            else -> colors.card
        },
        contentColor = if (onPink) colors.onAccent else colors.text,
    )
    val secondaryColor = if (onPink) colors.onAccent else colors.textSecondary
    val border = BorderStroke(dimens.borderThin, colors.outline)
    val elevation = CardDefaults.cardElevation(defaultElevation = dimens.none)

    val rowContent: @Composable ColumnScope.() -> Unit = {
        Row(
            modifier = Modifier
                .heightIn(min = dimens.minTouchTarget)
                .padding(dimens.spacingMd),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacingMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(dimens.iconSize))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = OpTijdTheme.typography.bodyBold)
                if (subtitle != null) {
                    Text(text = subtitle, style = OpTijdTheme.typography.caption, color = secondaryColor)
                }
            }
            trailing?.invoke()
        }
    }

    // No ripple: the fill change is the press feedback.
    CompositionLocalProvider(LocalRippleConfiguration provides null) {
        if (onClick != null) {
            Card(
                onClick = onClick,
                modifier = modifier.fillMaxWidth(),
                shape = dimens.cardShape,
                colors = cardColors,
                elevation = elevation,
                border = border,
                interactionSource = interactionSource,
                content = rowContent,
            )
        } else {
            Card(
                modifier = modifier.fillMaxWidth(),
                shape = dimens.cardShape,
                colors = cardColors,
                elevation = elevation,
                border = border,
                content = rowContent,
            )
        }
    }
}

@Preview
@Composable
private fun ListRowPreview() {
    OpTijdTheme {
        Column(
            modifier = Modifier.padding(OpTijdTheme.dimens.spacingLg),
            verticalArrangement = Arrangement.spacedBy(OpTijdTheme.dimens.spacingSm),
        ) {
            ListRow(
                title = "Brugge → Antwerpen-Centraal",
                subtitle = "via Gent-Sint-Pieters",
                onClick = {},
                leadingIcon = Icons.Rounded.Train,
                trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null) },
            )
            ListRow(
                title = "07:12 · IC 1830",
                subtitle = "Veiligste keuze",
                highlighted = true,
                trailing = { RiskChip(risk = 0.06) },
            )
        }
    }
}
