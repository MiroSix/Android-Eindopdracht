package be.vives.optijd.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import be.vives.optijd.domain.risk.RiskBand

/** Fill and text colour of a risk chip. */
data class RiskColors(val fill: Color, val content: Color)

/**
 * The pastel colours of each [RiskBand] (spec 08). `null` means the risk is unknown
 * ("?", too little data) and gets a neutral card colour.
 */
@Composable
@ReadOnlyComposable
fun riskColors(band: RiskBand?): RiskColors {
    val colors = OpTijdTheme.colors
    return when (band) {
        RiskBand.LOW -> RiskColors(colors.accentGreen, colors.onAccent)
        RiskBand.MEDIUM -> RiskColors(colors.accentYellow, colors.onAccent)
        RiskBand.HIGH -> RiskColors(colors.accentRed, colors.onAccent)
        null -> RiskColors(colors.card, colors.text)
    }
}
