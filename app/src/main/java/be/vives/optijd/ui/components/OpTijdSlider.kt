package be.vives.optijd.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * The Material 3 [Slider] with an OpTijd thumb and track: the filled part of the track and the
 * thumb are blue, the rest is card grey, and everything has an outline. M3's own track cannot
 * get a border, so thumb and track are drawn here; dragging, steps and accessibility stay M3's.
 */
@Composable
fun OpTijdSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val colors = OpTijdTheme.colors
    val dimens = OpTijdTheme.dimens
    val activeColor = if (enabled) colors.accentBlue else colors.card
    val outlineColor = if (enabled) colors.outline else colors.textMuted

    // Recreated when the range or steps change; the value is hoisted (it lives in the ViewModel),
    // so it is copied into the state on every recomposition, as M3's own value-based Slider did.
    val state = remember(steps, valueRange) { SliderState(value = value, steps = steps, trackRange = valueRange) }
    state.value = value

    Slider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        thumb = {
            Box(
                Modifier
                    .size(dimens.sliderThumbSize)
                    .background(activeColor, dimens.pillShape)
                    .border(dimens.borderThick, outlineColor, dimens.pillShape),
            )
        },
        track = { sliderState ->
            val range = sliderState.trackRange
            val span = range.endInclusive - range.start
            // Guard against an empty range (0/0 = NaN would crash the layout).
            val fraction = if (span > 0f) ((sliderState.value - range.start) / span).coerceIn(0f, 1f) else 0f
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(dimens.sliderTrackHeight)
                    .background(colors.card, dimens.pillShape)
                    .border(dimens.borderThin, outlineColor, dimens.pillShape),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(activeColor, dimens.pillShape)
                        .border(dimens.borderThin, outlineColor, dimens.pillShape),
                )
            }
        },
    )
}

@Preview
@Composable
private fun OpTijdSliderPreview() {
    OpTijdTheme {
        OpTijdSlider(
            value = 30f,
            onValueChange = {},
            valueRange = 0f..90f,
            modifier = Modifier.padding(OpTijdTheme.dimens.spacingLg),
        )
    }
}
