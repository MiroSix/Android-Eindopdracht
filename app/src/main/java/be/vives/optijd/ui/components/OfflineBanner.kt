package be.vives.optijd.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.R
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * Full-width yellow strip shown on top of a screen while the device is offline (spec 02),
 * with a thin outline along its bottom edge. TalkBack announces it when it appears.
 */
@Composable
fun OfflineBanner(modifier: Modifier = Modifier) {
    val colors = OpTijdTheme.colors
    val dimens = OpTijdTheme.dimens
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.accentYellow)
            .drawBehind {
                // Bottom border only; Modifier.border would draw all four sides.
                val stroke = dimens.borderThin.toPx()
                val y = size.height - stroke / 2
                drawLine(colors.outline, Offset(0f, y), Offset(size.width, y), stroke)
            }
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = dimens.spacingLg, vertical = dimens.spacingSm),
        horizontalArrangement = Arrangement.spacedBy(dimens.spacingSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = colors.onAccent,
            modifier = Modifier.size(dimens.iconSize),
        )
        Text(
            text = stringResource(R.string.offline_banner),
            style = OpTijdTheme.typography.label,
            color = colors.onAccent,
        )
    }
}

@Preview
@Composable
private fun OfflineBannerPreview() {
    OpTijdTheme {
        OfflineBanner()
    }
}
