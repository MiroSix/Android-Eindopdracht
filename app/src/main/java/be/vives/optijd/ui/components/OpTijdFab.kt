package be.vives.optijd.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.ui.theme.OpTijdTheme
import be.vives.optijd.ui.theme.pressableShadow

/**
 * The floating action button with icon and text (e.g. "+ Traject"): a blue pill with a thick
 * outline and the pressable offset shadow. The visible [text] also labels it for TalkBack,
 * so the icon is decorative.
 */
@Composable
fun OpTijdFab(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Add,
) {
    val colors = OpTijdTheme.colors
    val dimens = OpTijdTheme.dimens
    val shape = dimens.pillShape
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    CompositionLocalProvider(LocalRippleConfiguration provides null) {
        ExtendedFloatingActionButton(
            onClick = onClick,
            modifier = modifier
                .pressableShadow(shape, colors.outline, pressed)
                .border(dimens.borderThick, colors.outline, shape),
            shape = shape,
            containerColor = colors.accentBlue,
            contentColor = colors.onAccent,
            // Flat: the offset shadow replaces Material elevation.
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = dimens.none,
                pressedElevation = dimens.none,
                focusedElevation = dimens.none,
                hoveredElevation = dimens.none,
            ),
            interactionSource = interactionSource,
        ) {
            Icon(imageVector = icon, contentDescription = null)
            Text(
                text = text,
                style = OpTijdTheme.typography.button,
                modifier = Modifier.padding(start = dimens.spacingSm),
            )
        }
    }
}

@Preview
@Composable
private fun OpTijdFabPreview() {
    OpTijdTheme {
        OpTijdFab(text = "Traject", onClick = {}, modifier = Modifier.padding(OpTijdTheme.dimens.spacingLg))
    }
}
