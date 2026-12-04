package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * A selectable pill (day chips, Log route filter). It wraps the Material 3 [FilterChip], which
 * already tells TalkBack that it is selectable and whether it is selected. Selected chips turn
 * blue; there is no check-mark icon.
 */
@Composable
fun OpTijdChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = OpTijdTheme.colors
    val dimens = OpTijdTheme.dimens
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = text, style = OpTijdTheme.typography.label) },
        modifier = modifier.heightIn(min = dimens.minTouchTarget),
        enabled = enabled,
        shape = dimens.pillShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.background,
            labelColor = colors.text,
            selectedContainerColor = colors.accentBlue,
            selectedLabelColor = colors.onAccent,
            disabledContainerColor = colors.background,
            disabledLabelColor = colors.textMuted,
            disabledSelectedContainerColor = colors.card,
        ),
        elevation = null,
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = colors.outline,
            selectedBorderColor = colors.outline,
            disabledBorderColor = colors.textMuted,
            disabledSelectedBorderColor = colors.textMuted,
            borderWidth = dimens.borderThin,
            selectedBorderWidth = dimens.borderThin,
        ),
    )
}

@Preview
@Composable
private fun OpTijdChipPreview() {
    OpTijdTheme {
        Row(
            modifier = Modifier.padding(OpTijdTheme.dimens.spacingLg),
            horizontalArrangement = Arrangement.spacedBy(OpTijdTheme.dimens.spacingSm),
        ) {
            OpTijdChip(text = "Ma", selected = true, onClick = {})
            OpTijdChip(text = "Di", selected = false, onClick = {})
            OpTijdChip(text = "Za", selected = false, onClick = {}, enabled = false)
        }
    }
}
