package be.vives.optijd.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The OpTijd colour tokens (spec 08). Screens and components take every colour from here,
 * via [OpTijdTheme.colors], never from a `Color(…)` literal.
 */
@Immutable
data class OpTijdColors(
    val background: Color,
    val card: Color,
    val text: Color,
    val textSecondary: Color,
    /** Only for placeholders and disabled controls (too little contrast for real text). */
    val textMuted: Color,
    /** All borders and the hard offset shadows. */
    val outline: Color,
    val accentBlue: Color,
    val accentBlueLight: Color,
    val accentPink: Color,
    val accentYellow: Color,
    val accentGreen: Color,
    val accentRed: Color,
    /** Text and icons on any pastel accent; black in both themes. */
    val onAccent: Color,
    val positive: Color,
    val negative: Color,
    val overlay: Color,
)

// The pastel accents are the same in both themes and always carry black text.
private val AccentBlue = Color(0xFFADD3FF)
private val AccentBlueLight = Color(0xFFD5E8FF)
private val AccentPink = Color(0xFFF5D1FD)
private val AccentYellow = Color(0xFFFFF2B1)
private val AccentGreen = Color(0xFFBEFAC4)
private val AccentRed = Color(0xFFFFA7A7)
private val Black = Color(0xFF000000)

val LightColors = OpTijdColors(
    background = Color(0xFFFFFFFF),
    card = Color(0xFFF4F5F6),
    text = Black,
    textSecondary = Color(0xFF596170),
    textMuted = Color(0xFF9F9F9F),
    outline = Black,
    accentBlue = AccentBlue,
    accentBlueLight = AccentBlueLight,
    accentPink = AccentPink,
    accentYellow = AccentYellow,
    accentGreen = AccentGreen,
    accentRed = AccentRed,
    onAccent = Black,
    positive = Color(0xFF15803D),
    negative = Color(0xFFB91C1C),
    overlay = Color(0x80000000),
)

val DarkColors = OpTijdColors(
    background = Color(0xFF141414),
    card = Color(0xFF232323),
    text = Color(0xFFF2F2F2),
    textSecondary = Color(0xFFB4BAC5),
    textMuted = Color(0xFF8A8A8A),
    outline = Color(0xFFF2F2F2),
    accentBlue = AccentBlue,
    accentBlueLight = AccentBlueLight,
    accentPink = AccentPink,
    accentYellow = AccentYellow,
    accentGreen = AccentGreen,
    accentRed = AccentRed,
    onAccent = Black,
    positive = Color(0xFF4ADE80),
    negative = Color(0xFFF87171),
    overlay = Color(0xB3000000),
)
