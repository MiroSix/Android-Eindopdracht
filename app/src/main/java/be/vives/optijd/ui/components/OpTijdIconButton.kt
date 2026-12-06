package be.vives.optijd.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * An icon-only button with a 48 dp touch target (Material 3 [IconButton]). The
 * [contentDescription] is required, because there is no visible text to read out.
 */
@Composable
fun OpTijdIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = OpTijdTheme.colors.text,
            disabledContentColor = OpTijdTheme.colors.textMuted,
        ),
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

@Preview
@Composable
private fun OpTijdIconButtonPreview() {
    OpTijdTheme {
        OpTijdIconButton(icon = Icons.Rounded.Refresh, contentDescription = "Vernieuwen", onClick = {})
    }
}
