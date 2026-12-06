package be.vives.optijd.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

/** Rounded corners: 12 dp for small parts such as text fields, 16 dp for cards and dialogs. */
private val OpTijdShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp),
)

/**
 * The app theme (spec 08): Material 3 with the OpTijd colours, fonts and rounded shapes, light or
 * dark following the system setting. Dynamic colour is off, so the app always looks the same.
 */
@Composable
fun OpTijdTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // M3 has no slot for the "on time" green, so it is provided next to the Material theme.
    CompositionLocalProvider(LocalPositiveColor provides if (darkTheme) PositiveDark else PositiveLight) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = OpTijdTypography,
            shapes = OpTijdShapes,
            content = content,
        )
    }
}
