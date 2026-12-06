package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import be.vives.optijd.R
import be.vives.optijd.domain.risk.Reliability
import be.vives.optijd.ui.theme.OpTijdTheme
import kotlin.math.roundToInt

/**
 * The Reliability of a Route as small tiles: % on time, average and P90 delay, % cancelled and the
 * number of Trip Observations. With too little data ([reliability] null) one yellow tile explains why.
 */
@Composable
fun ReliabilityCard(reliability: Reliability?, observationCount: Int, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = stringResource(R.string.reliability_title), style = MaterialTheme.typography.titleLarge)
            if (reliability == null) {
                StatTile(
                    label = stringResource(R.string.reliability_samples),
                    value = stringResource(R.string.reliability_too_little),
                    hint = stringResource(R.string.reliability_too_little_hint, observationCount),
                    warning = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                // FlowRow: tiles wrap to the next line on narrow screens or with a large font size.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    maxItemsInEachRow = 2,
                ) {
                    val tile = Modifier.weight(1f).widthIn(min = 48.dp)
                    val notAvailable = stringResource(R.string.not_available)
                    StatTile(stringResource(R.string.reliability_on_time), percentage(reliability.onTimeShare), tile)
                    StatTile(
                        label = stringResource(R.string.reliability_average),
                        value = reliability.averageDelay?.let { stringResource(R.string.minutes_decimal, it) } ?: notAvailable,
                        modifier = tile,
                    )
                    StatTile(
                        label = stringResource(R.string.reliability_p90),
                        value = reliability.p90Delay?.let { stringResource(R.string.minutes_value, it) } ?: notAvailable,
                        modifier = tile,
                    )
                    StatTile(stringResource(R.string.reliability_cancelled), percentage(reliability.cancelledShare), tile)
                    StatTile(stringResource(R.string.reliability_samples), reliability.sampleSize.toString(), tile)
                }
            }
        }
    }
}

/**
 * One key figure: label, value and an optional hint. [warning] gives it the yellow fill (e.g. "too
 * little data"). TalkBack reads the tile as one item.
 */
@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    warning: Boolean = false,
) {
    val colors = if (warning) {
        CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary,
        )
    } else {
        CardDefaults.outlinedCardColors()
    }
    OutlinedCard(modifier = modifier.semantics(mergeDescendants = true) {}, colors = colors) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelMedium)
            Text(text = value, style = MaterialTheme.typography.titleLarge)
            if (hint != null) Text(text = hint, style = MaterialTheme.typography.bodySmall)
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
