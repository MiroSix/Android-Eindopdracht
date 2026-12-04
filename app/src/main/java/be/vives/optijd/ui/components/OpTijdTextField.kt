package be.vives.optijd.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.R
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * The app's text field: the label sits above the box, the box has a thin outline that becomes
 * thick while focused, and an [errorText] turns the outline red and is shown below.
 *
 * Built on [BasicTextField] with the Material 3 outlined decoration, because the stock
 * OutlinedTextField does not let us choose the border widths (2 dp / 3 dp in spec 08).
 * With [clearable] a "×" button appears when there is text (used for search fields).
 *
 * The `value`/`onValueChange` overload of BasicTextField is deprecated in favour of
 * `TextFieldState`, but Material 3's own (not deprecated) `OutlinedTextField(value: String)` is
 * built on exactly this overload. We keep it so screens use the same value/onValueChange state
 * hoisting as the course codelabs.
 */
@Suppress("DEPRECATION")
@Composable
fun OpTijdTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    clearable: Boolean = false,
    errorText: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val colors = OpTijdTheme.colors
    val dimens = OpTijdTheme.dimens
    val typography = OpTijdTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val isError = errorText != null

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.background,
        unfocusedContainerColor = colors.background,
        disabledContainerColor = colors.background,
        errorContainerColor = colors.background,
        focusedBorderColor = colors.outline,
        unfocusedBorderColor = colors.outline,
        disabledBorderColor = colors.textMuted,
        errorBorderColor = colors.negative,
        focusedLeadingIconColor = colors.textSecondary,
        unfocusedLeadingIconColor = colors.textSecondary,
        errorLeadingIconColor = colors.textSecondary,
        focusedTrailingIconColor = colors.text,
        unfocusedTrailingIconColor = colors.text,
        errorTrailingIconColor = colors.text,
        focusedPlaceholderColor = colors.textMuted,
        unfocusedPlaceholderColor = colors.textMuted,
        errorPlaceholderColor = colors.textMuted,
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(dimens.spacingXs)) {
        Text(text = label, style = typography.label, color = colors.text)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            // The visible label is a separate Text above the box, so give the field itself the
            // label as well; otherwise TalkBack only says "edit box".
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = label },
            enabled = enabled,
            textStyle = typography.body.copy(color = if (enabled) colors.text else colors.textMuted),
            keyboardOptions = keyboardOptions,
            singleLine = singleLine,
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            cursorBrush = SolidColor(if (isError) colors.negative else colors.text),
            decorationBox = { innerTextField ->
                OutlinedTextFieldDefaults.DecorationBox(
                    value = value,
                    innerTextField = innerTextField,
                    enabled = enabled,
                    singleLine = singleLine,
                    visualTransformation = visualTransformation,
                    interactionSource = interactionSource,
                    isError = isError,
                    placeholder = placeholder?.let { { Text(text = it, style = typography.body) } },
                    leadingIcon = leadingIcon?.let { { Icon(imageVector = it, contentDescription = null) } },
                    trailingIcon = if (clearable && value.isNotEmpty()) {
                        {
                            OpTijdIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_clear_text),
                                onClick = { onValueChange("") },
                            )
                        }
                    } else {
                        null
                    },
                    colors = fieldColors,
                    contentPadding = PaddingValues(dimens.spacingMd),
                    container = {
                        // The border is drawn inside the box, so a thicker focus border
                        // does not change the field's size.
                        OutlinedTextFieldDefaults.Container(
                            enabled = enabled,
                            isError = isError,
                            interactionSource = interactionSource,
                            colors = fieldColors,
                            shape = dimens.inputShape,
                            focusedBorderThickness = dimens.borderThick,
                            unfocusedBorderThickness = dimens.borderThin,
                        )
                    },
                )
            },
        )
        if (errorText != null) {
            ErrorText(text = errorText)
        }
    }
}

@Preview
@Composable
private fun OpTijdTextFieldPreview() {
    OpTijdTheme {
        Column(
            modifier = Modifier.padding(OpTijdTheme.dimens.spacingLg),
            verticalArrangement = Arrangement.spacedBy(OpTijdTheme.dimens.spacingLg),
        ) {
            OpTijdTextField(
                value = "Gent",
                onValueChange = {},
                label = "Station",
                leadingIcon = Icons.Rounded.Search,
                clearable = true,
            )
            OpTijdTextField(value = "", onValueChange = {}, label = "Trein", placeholder = "IC 1832")
            OpTijdTextField(value = "x", onValueChange = {}, label = "Vertraging", errorText = "Geef een getal")
        }
    }
}
