package be.vives.optijd.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import be.vives.optijd.R
import be.vives.optijd.domain.risk.RiskBand
import be.vives.optijd.ui.theme.OpTijdTheme
import be.vives.optijd.ui.theme.riskColors
import kotlin.math.roundToInt

/**
 * Shows a Transfer Risk as a pill in its band colour, e.g. "23%". [risk] is 0.0–1.0, or null when
 * there is too little data ("?"). The percentage is always visible and TalkBack also reads the
 * band name, so colour is never the only signal.
 */
@Composable
fun RiskChip(risk: Double?, modifier: Modifier = Modifier) {
    // A non-finite value (e.g. NaN from 0/0) is shown as unknown instead of crashing in roundToInt.
    val percentage = risk?.takeIf { it.isFinite() }?.let { (it * 100).roundToInt() }
    // The band is taken from the rounded percentage, so the colour always matches the visible
    // text (0.198 shows "20%" and must then be Medium, not Low).
    val band = percentage?.let { RiskBand.of(it / 100.0) }
    val chipColors = riskColors(band)

    val text: String
    val description: String
    if (percentage == null) {
        text = stringResource(R.string.risk_unknown)
        description = stringResource(R.string.risk_chip_unknown_description)
    } else {
        text = stringResource(R.string.risk_percentage, percentage)
        val bandName = when (band) {
            RiskBand.LOW -> stringResource(R.string.risk_band_low)
            RiskBand.MEDIUM -> stringResource(R.string.risk_band_medium)
            else -> stringResource(R.string.risk_band_high)
        }
        description = stringResource(R.string.risk_chip_description, text, bandName)
    }

    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = chipColors.content,
        modifier = modifier
            .clearAndSetSemantics { contentDescription = description }
            .background(chipColors.fill, CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

@Preview
@Composable
private fun RiskChipPreview() {
    OpTijdTheme {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RiskChip(risk = 0.06)
            RiskChip(risk = 0.35)
            RiskChip(risk = 0.6)
            RiskChip(risk = null)
        }
    }
}
