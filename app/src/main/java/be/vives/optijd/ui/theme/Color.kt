package be.vives.optijd.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// The OpTijd palette (spec 08). Screens take colours from MaterialTheme.colorScheme, never from here.

// The pastel accents are the same in both themes and always carry black text.
private val AccentBlue = Color(0xFFADD3FF)
private val AccentYellow = Color(0xFFFFF2B1)
private val Black = Color(0xFF000000)

/** Light theme: white background, light grey cards, black text and outlines. */
val LightColorScheme = lightColorScheme(
    // Text buttons, switches, pickers and spinners use the text colour; the pastel blue sits in the
    // container slots (FAB, tonal buttons, selected tab and chips), always with black text.
    primary = Black,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = AccentBlue,
    onPrimaryContainer = Black,
    // Used for the selected tab label: the normal text colour.
    secondary = Black,
    onSecondary = Color(0xFFFFFFFF),
    // Used by NavigationBar as the selected-tab indicator and by selected FilterChips.
    secondaryContainer = AccentBlue,
    onSecondaryContainer = Black,
    // The yellow of the offline banner and "too little data".
    tertiary = AccentYellow,
    onTertiary = Black,
    tertiaryContainer = AccentYellow,
    onTertiaryContainer = Black,
    background = Color(0xFFFFFFFF),
    onBackground = Black,
    surface = Color(0xFFFFFFFF),
    onSurface = Black,
    onSurfaceVariant = Color(0xFF596170),
    // Cards use the container colours.
    surfaceContainerLow = Color(0xFFF4F5F6),
    surfaceContainer = Color(0xFFF4F5F6),
    surfaceContainerHigh = Color(0xFFF4F5F6),
    surfaceContainerHighest = Color(0xFFF4F5F6),
    outline = Black,
    outlineVariant = Color(0xFF9F9F9F),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF),
)

/** Dark theme: near-black background, dark grey cards, light text and outlines. */
val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF2F2F2),
    onPrimary = Black,
    primaryContainer = AccentBlue,
    onPrimaryContainer = Black,
    secondary = Color(0xFFF2F2F2),
    onSecondary = Black,
    secondaryContainer = AccentBlue,
    onSecondaryContainer = Black,
    tertiary = AccentYellow,
    onTertiary = Black,
    tertiaryContainer = AccentYellow,
    onTertiaryContainer = Black,
    background = Color(0xFF141414),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF141414),
    onSurface = Color(0xFFF2F2F2),
    onSurfaceVariant = Color(0xFFB4BAC5),
    surfaceContainerLow = Color(0xFF232323),
    surfaceContainer = Color(0xFF232323),
    surfaceContainerHigh = Color(0xFF232323),
    surfaceContainerHighest = Color(0xFF232323),
    outline = Color(0xFFF2F2F2),
    outlineVariant = Color(0xFF8A8A8A),
    error = Color(0xFFF87171),
    onError = Black,
)
