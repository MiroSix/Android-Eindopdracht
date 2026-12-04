package be.vives.optijd.ui.screens.routeeditor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import be.vives.optijd.R
import be.vives.optijd.domain.model.Station
import be.vives.optijd.ui.components.ButtonVariant
import be.vives.optijd.ui.components.DayChips
import be.vives.optijd.ui.components.ErrorText
import be.vives.optijd.ui.components.LoadingView
import be.vives.optijd.ui.components.MessageEffect
import be.vives.optijd.ui.components.OfflineBanner
import be.vives.optijd.ui.components.OpTijdButton
import be.vives.optijd.ui.components.OpTijdConfirmDialog
import be.vives.optijd.ui.components.OpTijdIconButton
import be.vives.optijd.ui.components.OpTijdTextField
import be.vives.optijd.ui.components.OpTijdTimePickerDialog
import be.vives.optijd.ui.components.OpTijdTopBar
import be.vives.optijd.ui.components.StateView
import be.vives.optijd.ui.components.StationPicker
import be.vives.optijd.ui.components.SwitchRow
import be.vives.optijd.ui.components.formatTime
import be.vives.optijd.ui.screens.CloseEvent
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.DayOfWeek
import java.time.LocalTime

/**
 * Stateful Route Editor (spec 04 screen 3). Closes itself after a save ([onSaved], pops one
 * screen) or a delete ([onDeleted], back to My Routes).
 */
@Composable
fun RouteEditorScreen(
    viewModel: RouteEditorViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onDeleted: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    MessageEffect(state.message, snackbarHostState, viewModel::onMessageShown)

    LaunchedEffect(state.closeEvent) {
        when (state.closeEvent) {
            CloseEvent.SAVED -> onSaved()
            CloseEvent.DELETED -> onDeleted()
            null -> Unit
        }
    }

    Scaffold(
        topBar = {
            OpTijdTopBar(
                title = stringResource(if (state.isEditMode) R.string.route_editor_title_edit else R.string.route_editor_title_new),
                onBack = onBack,
                actions = {
                    if (state.isEditMode && !state.notFound) {
                        OpTijdIconButton(
                            icon = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            onClick = { showDeleteDialog = true },
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = OpTijdTheme.colors.background,
    ) { innerPadding ->
        if (state.isLoading) {
            LoadingView(Modifier.padding(innerPadding))
        } else if (state.notFound) {
            StateView(
                icon = Icons.Rounded.ErrorOutline,
                message = stringResource(R.string.error_route_not_found),
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            RouteEditorContent(
                state = state,
                onLabelChange = viewModel::onLabelChange,
                onStationQueryChange = viewModel::onStationQueryChange,
                onStationSelected = viewModel::onStationSelected,
                onTransferToggle = viewModel::onTransferToggle,
                onDayToggle = viewModel::onDayToggle,
                onWindowStartChange = viewModel::onWindowStartChange,
                onWindowEndChange = viewModel::onWindowEndChange,
                onSave = viewModel::onSave,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    if (showDeleteDialog) {
        OpTijdConfirmDialog(
            title = stringResource(R.string.route_delete_title),
            message = stringResource(R.string.route_delete_message),
            confirmText = stringResource(R.string.action_delete),
            onConfirm = {
                showDeleteDialog = false
                viewModel.onDelete()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

/** Which end of the Departure Window the time picker is changing. */
private enum class WindowEnd { START, END }

/** Stateless Route form: label, Stations, transfer, travel days, Departure Window and Save. */
@Composable
fun RouteEditorContent(
    state: RouteEditorUiState,
    onLabelChange: (String) -> Unit,
    onStationQueryChange: (StationField, String) -> Unit,
    onStationSelected: (StationField, Station) -> Unit,
    onTransferToggle: (Boolean) -> Unit,
    onDayToggle: (DayOfWeek) -> Unit,
    onWindowStartChange: (LocalTime) -> Unit,
    onWindowEndChange: (LocalTime) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = OpTijdTheme.dimens
    val colors = OpTijdTheme.colors
    val typography = OpTijdTheme.typography
    val form = state.form
    val start = LocalTime.ofSecondOfDay(form.windowStartMinute * 60L)
    val end = LocalTime.ofSecondOfDay(form.windowEndMinute * 60L)
    // Which time picker is open; saveable, so an open picker survives rotation.
    var picking by rememberSaveable { mutableStateOf<WindowEnd?>(null) }

    @Composable
    fun stationPicker(field: StationField, label: Int, query: String, error: Int?) = StationPicker(
        label = stringResource(label),
        query = query,
        onQueryChange = { onStationQueryChange(field, it) },
        suggestions = state.suggestions,
        expanded = state.activeField == field,
        onSelect = { onStationSelected(field, it) },
        errorText = error?.let { stringResource(it) },
        enabled = !state.stationsUnavailable,
        modifier = Modifier.fillMaxWidth(),
    )

    Column(modifier = modifier.fillMaxSize().imePadding()) {
        if (state.stationsUnavailable) OfflineBanner()
        Box(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.widthIn(max = dimens.contentMaxWidth).fillMaxWidth().padding(dimens.spacingLg),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingLg),
            ) {
                if (state.stationsUnavailable) {
                    Text(text = stringResource(R.string.route_stations_unavailable), style = typography.body, color = colors.text)
                }
                OpTijdTextField(
                    value = form.label,
                    onValueChange = onLabelChange,
                    label = stringResource(R.string.route_label),
                    placeholder = stringResource(R.string.route_label_placeholder),
                    errorText = state.errors.label?.let { stringResource(it) },
                    modifier = Modifier.fillMaxWidth(),
                )
                stationPicker(StationField.FROM, R.string.route_from, form.fromQuery, state.errors.from)
                stationPicker(StationField.TO, R.string.route_to, form.toQuery, state.errors.to)
                SwitchRow(text = stringResource(R.string.route_has_transfer), checked = form.hasTransfer, onCheckedChange = onTransferToggle)
                if (form.hasTransfer) {
                    stationPicker(StationField.TRANSFER, R.string.route_transfer, form.transferQuery, state.errors.transfer)
                }

                Column(verticalArrangement = Arrangement.spacedBy(dimens.spacingSm)) {
                    Text(text = stringResource(R.string.route_days), style = typography.label, color = colors.text)
                    DayChips(selected = form.days.map { DayOfWeek.of(it) }.toSet(), onToggle = onDayToggle)
                    state.errors.days?.let { ErrorText(stringResource(it)) }
                }

                Column(verticalArrangement = Arrangement.spacedBy(dimens.spacingSm)) {
                    Text(text = stringResource(R.string.route_window), style = typography.label, color = colors.text)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(dimens.spacingSm),
                        verticalArrangement = Arrangement.spacedBy(dimens.spacingSm),
                    ) {
                        val startDescription = stringResource(R.string.route_window_start_description, formatTime(start))
                        val endDescription = stringResource(R.string.route_window_end_description, formatTime(end))
                        OpTijdButton(
                            text = stringResource(R.string.route_window_start, formatTime(start)),
                            onClick = { picking = WindowEnd.START },
                            variant = ButtonVariant.SECONDARY,
                            modifier = Modifier.semantics { contentDescription = startDescription },
                        )
                        OpTijdButton(
                            text = stringResource(R.string.route_window_end, formatTime(end)),
                            onClick = { picking = WindowEnd.END },
                            variant = ButtonVariant.SECONDARY,
                            modifier = Modifier.semantics { contentDescription = endDescription },
                        )
                    }
                    state.errors.window?.let { ErrorText(stringResource(it)) }
                }

                OpTijdButton(
                    text = stringResource(R.string.action_save),
                    onClick = onSave,
                    enabled = !state.stationsUnavailable,
                    loading = state.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    picking?.let { which ->
        OpTijdTimePickerDialog(
            title = stringResource(R.string.route_window),
            initial = if (which == WindowEnd.START) start else end,
            onConfirm = { time ->
                if (which == WindowEnd.START) onWindowStartChange(time) else onWindowEndChange(time)
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteEditorContentPreview() {
    val gent = Station("2", "Gent-Sint-Pieters", 0.0, 0.0)
    OpTijdTheme {
        RouteEditorContent(
            state = RouteEditorUiState(
                form = RouteForm(
                    label = "Naar het werk",
                    from = Station("1", "Brugge", 0.0, 0.0),
                    fromQuery = "Brugge",
                    toQuery = "Antw",
                    hasTransfer = true,
                    transfer = gent,
                    transferQuery = gent.name,
                ),
                activeField = StationField.TO,
                suggestions = listOf(Station("3", "Antwerpen-Centraal", 0.0, 0.0)),
                errors = RouteFormErrors(window = R.string.error_window_too_long),
            ),
            onLabelChange = {},
            onStationQueryChange = { _, _ -> },
            onStationSelected = { _, _ -> },
            onTransferToggle = {},
            onDayToggle = {},
            onWindowStartChange = {},
            onWindowEndChange = {},
            onSave = {},
        )
    }
}
