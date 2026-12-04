package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * The Material 3 [Switch] in OpTijd colours: blue when on, card grey when off, always with an
 * outline. The caller places it next to a text label (or gives it a content description).
 */
@Composable
fun OpTijdSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = OpTijdTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            // Black on the pastel blue track in both themes (a light thumb would vanish in dark mode).
            checkedThumbColor = colors.onAccent,
            checkedTrackColor = colors.accentBlue,
            checkedBorderColor = colors.outline,
            checkedIconColor = colors.accentBlue,
            uncheckedThumbColor = colors.outline,
            uncheckedTrackColor = colors.card,
            uncheckedBorderColor = colors.outline,
            uncheckedIconColor = colors.card,
            disabledCheckedThumbColor = colors.textMuted,
            disabledCheckedTrackColor = colors.card,
            disabledCheckedBorderColor = colors.textMuted,
            disabledUncheckedThumbColor = colors.textMuted,
            disabledUncheckedTrackColor = colors.card,
            disabledUncheckedBorderColor = colors.textMuted,
        ),
    )
}

@Preview
@Composable
private fun OpTijdSwitchPreview() {
    OpTijdTheme {
        Row {
            OpTijdSwitch(checked = true, onCheckedChange = {})
            OpTijdSwitch(checked = false, onCheckedChange = {})
        }
    }
}
