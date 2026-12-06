package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * A text with an [OpTijdSwitch] on the right. The whole row toggles, so the touch target is
 * large, and TalkBack reads text and state as one switch.
 */
@Composable
fun SwitchRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val dimens = OpTijdTheme.dimens
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = dimens.minTouchTarget)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.spacedBy(dimens.spacingMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = OpTijdTheme.typography.body, color = OpTijdTheme.colors.text, modifier = Modifier.weight(1f))
        // The row carries the semantics; the switch itself would be announced a second time.
        OpTijdSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.clearAndSetSemantics {})
    }
}

@Preview(showBackground = true)
@Composable
private fun SwitchRowPreview() {
    OpTijdTheme {
        SwitchRow(text = "Met overstap", checked = true, onCheckedChange = {})
    }
}
