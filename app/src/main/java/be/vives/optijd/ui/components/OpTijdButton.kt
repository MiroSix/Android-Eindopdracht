package be.vives.optijd.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.ui.theme.OpTijdTheme
import be.vives.optijd.ui.theme.pressableShadow

/** The four looks of [OpTijdButton] (spec 08). */
enum class ButtonVariant { PRIMARY, SECONDARY, ACCENT, DANGER }

/**
 * The app's button: a pill with a thick outline and a hard offset shadow that "pushes in"
 * when pressed. It wraps the Material 3 [Button], so only the look is custom.
 *
 * While [loading], a small spinner is shown and clicks are ignored; the button keeps its
 * normal look so the layout does not jump.
 */
@Composable
fun OpTijdButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.PRIMARY,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = OpTijdTheme.colors
    val dimens = OpTijdTheme.dimens
    val shape = dimens.pillShape
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val fill = when (variant) {
        ButtonVariant.PRIMARY -> colors.accentBlue
        ButtonVariant.SECONDARY -> colors.card
        ButtonVariant.ACCENT -> colors.accentPink
        ButtonVariant.DANGER -> colors.accentRed
    }
    val content = if (variant == ButtonVariant.SECONDARY) colors.text else colors.onAccent

    // No ripple: the pressed offset is the press feedback.
    CompositionLocalProvider(LocalRippleConfiguration provides null) {
        Button(
            onClick = { if (!loading) onClick() },
            modifier = modifier
                // While loading the button must not look pushed in, since the press does nothing.
                .pressableShadow(shape, colors.outline, pressed && !loading, enabled = enabled)
                .defaultMinSize(minHeight = dimens.minTouchTarget),
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = fill,
                contentColor = content,
                disabledContainerColor = colors.card,
                disabledContentColor = colors.textMuted,
            ),
            elevation = null,
            border = BorderStroke(dimens.borderThick, if (enabled) colors.outline else colors.textMuted),
            contentPadding = PaddingValues(horizontal = dimens.spacingXl, vertical = dimens.spacingSm),
            interactionSource = interactionSource,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(dimens.spinnerSmall),
                    color = content,
                    strokeWidth = dimens.borderThin,
                )
                Spacer(Modifier.width(dimens.spacingSm))
            }
            Text(text = text, style = OpTijdTheme.typography.button)
        }
    }
}

@Preview
@Composable
private fun OpTijdButtonPreview() {
    OpTijdTheme {
        Column(Modifier.padding(OpTijdTheme.dimens.spacingLg)) {
            ButtonVariant.entries.forEach { variant ->
                OpTijdButton(text = variant.name, onClick = {}, variant = variant)
                Spacer(Modifier.size(OpTijdTheme.dimens.spacingMd))
            }
            OpTijdButton(text = "Laden", onClick = {}, loading = true)
            Spacer(Modifier.size(OpTijdTheme.dimens.spacingMd))
            OpTijdButton(text = "Uit", onClick = {}, enabled = false)
        }
    }
}
