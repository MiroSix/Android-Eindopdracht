package be.vives.optijd.ui.components

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import be.vives.optijd.R
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

// Material 3 time and date picker dialogs with the app's buttons and colours. The pickers
// themselves get their colours from the Material colour scheme mapped in OpTijdTheme.

/** A 24-hour [TimePicker] in a dialog; [onConfirm] gets the chosen time. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpTijdTimePickerDialog(
    title: String,
    initial: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = OpTijdTheme.typography.heading) },
        confirmButton = {
            OpTijdButton(
                text = stringResource(R.string.action_ok),
                onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) },
            )
        },
        dismissButton = {
            OpTijdButton(text = stringResource(R.string.action_cancel), onClick = onDismiss, variant = ButtonVariant.SECONDARY)
        },
        shape = OpTijdTheme.dimens.cardShape,
        containerColor = OpTijdTheme.colors.background,
    ) {
        TimePicker(state = state)
    }
}

/** A [DatePicker] in a dialog; [onConfirm] gets the chosen date. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpTijdDatePickerDialog(
    initial: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    // The DatePicker works with UTC midnight in epoch millis.
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            OpTijdButton(
                text = stringResource(R.string.action_ok),
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis == null) onDismiss()
                    else onConfirm(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                },
            )
        },
        dismissButton = {
            OpTijdButton(text = stringResource(R.string.action_cancel), onClick = onDismiss, variant = ButtonVariant.SECONDARY)
        },
        shape = OpTijdTheme.dimens.cardShape,
    ) {
        DatePicker(state = state)
    }
}
