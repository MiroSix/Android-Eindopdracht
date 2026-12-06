package be.vives.optijd.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import be.vives.optijd.domain.risk.RiskBand

// Colours Material 3 has no slot for (spec 08): the risk bands, the Safest Departure pink and
// the "on time" green.

private val RiskLow = Color(0xFFBEFAC4)
private val RiskMedium = Color(0xFFFFF2B1)
private val RiskHigh = Color(0xFFFFA7A7)

/** Fill of the Safest Departure row; the same in both themes, always with [OnPastel] text. */
val SafestPink = Color(0xFFF5D1FD)

/** Text on every pastel fill (Safest pink, risk colours): black in both themes, for contrast. */
val OnPastel = Color.Black

internal val PositiveLight = Color(0xFF15803D)
internal val PositiveDark = Color(0xFF4ADE80)
internal val LocalPositiveColor = staticCompositionLocalOf { PositiveLight }

/** Green text for "on time" (a delay of 0 or less); its counterpart is `colorScheme.error`. */
val positiveColor: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalPositiveColor.current

/** Fill and text colour of a risk chip. */
data class RiskColors(val fill: Color, val content: Color)

/**
 * The pastel colour of each [RiskBand], the same in light and dark theme. `null` means the risk
 * is unknown ("?", too little data) and gets the background colour, so it stands out on a card.
 */
@Composable
@ReadOnlyComposable
fun riskColors(band: RiskBand?): RiskColors = when (band) {
    RiskBand.LOW -> RiskColors(RiskLow, OnPastel)
    RiskBand.MEDIUM -> RiskColors(RiskMedium, OnPastel)
    RiskBand.HIGH -> RiskColors(RiskHigh, OnPastel)
    null -> RiskColors(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface)
}
