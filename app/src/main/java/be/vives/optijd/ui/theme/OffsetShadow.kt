package be.vives.optijd.ui.theme

import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws the neo-brutalist hard shadow: the same [shape], filled with [color], moved [offset]
 * right and down, without blur. It replaces Material elevation everywhere (spec 08).
 */
fun Modifier.offsetShadow(
    shape: Shape,
    color: Color,
    offset: Dp = OpTijdDimens.shadowOffset,
    enabled: Boolean = true,
): Modifier =
    if (!enabled) this else drawBehind {
        val o = offset.toPx()
        translate(o, o) { drawOutline(shape.createOutline(size, layoutDirection, this), color) }
    }

/**
 * Shadow for pressable components (buttons, FAB): while [pressed], the shadow disappears and the
 * component moves onto where the shadow was, so it looks physically pushed in.
 */
fun Modifier.pressableShadow(
    shape: Shape,
    color: Color,
    pressed: Boolean,
    enabled: Boolean = true,
): Modifier {
    val shift = if (pressed) OpTijdDimens.shadowOffset else 0.dp
    return this
        .offset(x = shift, y = shift)
        .offsetShadow(shape, color, enabled = enabled && !pressed)
}
