package be.vives.optijd.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalOpTijdColors = staticCompositionLocalOf { LightColors }

/**
 * The app theme: light or dark following the system setting, dynamic colour off (spec 08).
 * It provides the OpTijd tokens and also fills the Material 3 theme, so stock M3 components
 * pick up the same colours and fonts.
 */
@Composable
fun OpTijdTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(LocalOpTijdColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(darkTheme),
            typography = OpTijdTheme.typography.toMaterialTypography(),
            content = content,
        )
    }
}

/** Access to the tokens inside composables: `OpTijdTheme.colors.card`, `OpTijdTheme.typography.body` … */
object OpTijdTheme {
    val colors: OpTijdColors
        @Composable
        @ReadOnlyComposable
        get() = LocalOpTijdColors.current

    val typography = OpTijdTypography()

    val dimens = OpTijdDimens
}

/** The Material 3 colour mapping from spec 08. */
private fun OpTijdColors.toColorScheme(darkTheme: Boolean): ColorScheme {
    val base = if (darkTheme) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accentBlue,
        onPrimary = onAccent,
        primaryContainer = accentBlue,
        onPrimaryContainer = onAccent,
        secondary = accentPink,
        onSecondary = onAccent,
        // Used by NavigationBar as the selected-tab indicator pill.
        secondaryContainer = accentBlue,
        onSecondaryContainer = onAccent,
        tertiary = accentYellow,
        onTertiary = onAccent,
        background = background,
        onBackground = text,
        surface = background,
        onSurface = text,
        // Tonal elevation must never tint surfaces.
        surfaceTint = background,
        surfaceVariant = card,
        onSurfaceVariant = textSecondary,
        surfaceContainerLowest = card,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = card,
        surfaceContainerHighest = card,
        outline = outline,
        outlineVariant = outline,
        error = negative,
        onError = background,
        scrim = overlay,
    )
}
