package be.vives.optijd.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Sizes, radii, border widths and spacing of the OpTijd style (spec 08).
 * They are the same in light and dark theme, so this is a plain object.
 */
object OpTijdDimens {
    /** No elevation anywhere: the offset shadow replaces it. */
    val none = 0.dp

    val radiusCard = 16.dp
    val radiusInput = 12.dp

    /** Buttons, FAB, key tiles, dialogs, focused input, bottom-bar top line. */
    val borderThick = 3.dp

    /** Cards, list rows, inputs, chips. */
    val borderThin = 2.dp

    val spacingXs = 4.dp
    val spacingSm = 8.dp
    val spacingMd = 12.dp
    val spacingLg = 16.dp
    val spacingXl = 24.dp

    val minTouchTarget = 48.dp
    val iconSize = 24.dp
    val stateIconSize = 48.dp
    val logoSize = 112.dp
    val spinnerSmall = 16.dp
    val sliderThumbSize = 24.dp
    val sliderTrackHeight = 12.dp

    /** How far the hard shadow sits to the right and below its component. */
    val shadowOffset = 3.dp

    /** Content is centred at this width on tablets. */
    val contentMaxWidth = 600.dp

    /** The Station suggestions under a StationPicker scroll within this height. */
    val suggestionsMaxHeight = 240.dp

    /** Extra space at the end of a list, so the floating action button does not cover the last row. */
    val fabClearance = 88.dp

    val cardShape = RoundedCornerShape(radiusCard)
    val inputShape = RoundedCornerShape(radiusInput)
    val pillShape = CircleShape
}
