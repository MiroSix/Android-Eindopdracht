package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.R
import be.vives.optijd.domain.risk.Reliability
import be.vives.optijd.ui.theme.OpTijdTheme
import kotlin.math.roundToInt

/**
 * The Reliability of a Route as stat tiles: % on time, average and P90 delay, % cancelled and the
 * number of Trip Observations. With too little data ([reliability] null) one yellow tile explains
 * why. [onInsights] adds the "Inzichten" button (Route Detail).
 */
@Composable
fun ReliabilityCard(
    reliability: Reliability?,
    observationCount: Int,
    modifier: Modifier = Modifier,
    onInsights: (() -> Unit)? = null,
) {
    val dimens = OpTijdTheme.dimens
    OpTijdCard(modifier = modifier) {
        Text(text = stringResource(R.string.reliability_title), style = OpTijdTheme.typography.heading)
        if (reliability == null) {
            StatTile(
                label = stringResource(R.string.reliability_samples),
                value = stringResource(R.string.reliability_too_little),
                hint = stringResource(R.string.reliability_too_little_hint, observationCount),
                warning = true,
                compact = true,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            // FlowRow: tiles wrap to the next line on narrow screens or with a large font size.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(dimens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingMd),
                maxItemsInEachRow = 2,
            ) {
                val tile = Modifier.weight(1f).widthIn(min = dimens.minTouchTarget)
                StatTile(stringResource(R.string.reliability_on_time), percentage(reliability.onTimeShare), tile, compact = true)
                StatTile(
                    label = stringResource(R.string.reliability_average),
                    value = reliability.averageDelay?.let { stringResource(R.string.minutes_decimal, it) }
                        ?: stringResource(R.string.not_available),
                    modifier = tile,
                    compact = true,
                )
                StatTile(
                    label = stringResource(R.string.reliability_p90),
                    value = reliability.p90Delay?.let { stringResource(R.string.minutes_value, it) }
                        ?: stringResource(R.string.not_available),
                    modifier = tile,
                    compact = true,
                )
                StatTile(stringResource(R.string.reliability_cancelled), percentage(reliability.cancelledShare), tile, compact = true)
                StatTile(
                    label = stringResource(R.string.reliability_samples),
                    value = reliability.sampleSize.toString(),
                    modifier = tile,
                    compact = true,
                )
            }
        }
        if (onInsights != null) {
            OpTijdButton(
                text = stringResource(R.string.action_insights),
                onClick = onInsights,
                variant = ButtonVariant.SECONDARY,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun percentage(share: Double): String = stringResource(R.string.percentage, (share * 100).roundToInt())

@Preview
@Composable
private fun ReliabilityCardPreview() {
    OpTijdTheme {
        ReliabilityCard(
            reliability = Reliability(onTimeShare = 0.72, averageDelay = 2.4, p90Delay = 7, cancelledShare = 0.04, sampleSize = 24),
            observationCount = 24,
            onInsights = {},
        )
    }
}

@Preview
@Composable
private fun ReliabilityCardTooLittlePreview() {
    OpTijdTheme {
        ReliabilityCard(reliability = null, observationCount = 3)
    }
}
