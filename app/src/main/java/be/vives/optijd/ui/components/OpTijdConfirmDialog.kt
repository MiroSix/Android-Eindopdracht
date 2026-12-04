package be.vives.optijd.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.R
import be.vives.optijd.ui.theme.OpTijdTheme
import be.vives.optijd.ui.theme.offsetShadow

/**
 * A confirmation dialog (e.g. before deleting a Route): title, message, and a "Annuleren"
 * button next to the [confirmText] action. Built on the Material 3 [BasicAlertDialog] (the alert
 * dialog with custom content), so it gets the OpTijd box: thick outline, radius 16, offset shadow.
 */
@Composable
fun OpTijdConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmVariant: ButtonVariant = ButtonVariant.DANGER,
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        ConfirmDialogContent(title, message, confirmText, onConfirm, onDismiss, confirmVariant)
    }
}

/** The dialog box itself, separate from the window so it can be previewed. */
@Composable
private fun ConfirmDialogContent(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmVariant: ButtonVariant,
) {
    val colors = OpTijdTheme.colors
    val dimens = OpTijdTheme.dimens
    val shape = dimens.cardShape
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .offsetShadow(shape, colors.outline)
            .background(colors.background, shape)
            .border(dimens.borderThick, colors.outline, shape)
            .padding(dimens.spacingXl),
        verticalArrangement = Arrangement.spacedBy(dimens.spacingLg),
    ) {
        Text(text = title, style = OpTijdTheme.typography.heading, color = colors.text)
        Text(text = message, style = OpTijdTheme.typography.body, color = colors.text)
        // FlowRow: with a large font size the buttons wrap instead of being squeezed.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacingSm, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(dimens.spacingSm),
        ) {
            OpTijdButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                variant = ButtonVariant.SECONDARY,
            )
            OpTijdButton(text = confirmText, onClick = onConfirm, variant = confirmVariant)
        }
    }
}

@Preview
@Composable
private fun ConfirmDialogPreview() {
    OpTijdTheme {
        ConfirmDialogContent(
            title = "Traject verwijderen?",
            message = "Alle ritten van dit traject worden ook verwijderd.",
            confirmText = "Verwijderen",
            onConfirm = {},
            onDismiss = {},
            confirmVariant = ButtonVariant.DANGER,
        )
    }
}
