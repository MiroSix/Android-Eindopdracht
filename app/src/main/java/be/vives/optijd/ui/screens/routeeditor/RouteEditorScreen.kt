package be.vives.optijd.ui.screens.routeeditor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import be.vives.optijd.R
import be.vives.optijd.domain.model.Station
import be.vives.optijd.ui.components.LoadingView
import be.vives.optijd.ui.components.MessageEffect
import be.vives.optijd.ui.components.OfflineBanner
import be.vives.optijd.ui.components.OpTijdTimePickerDialog
import be.vives.optijd.ui.components.StateView
import be.vives.optijd.ui.components.StationPicker
import be.vives.optijd.ui.components.dayName
import be.vives.optijd.ui.components.formatTime
import be.vives.optijd.ui.screens.CloseEvent
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.DayOfWeek

/**
 * Stateful Route Editor (spec 04 screen 3). Closes itself after a save ([onSaved], pops one
 * screen) or a delete ([onDeleted], back to My Routes).
 */
@OptIn(ExperimentalMaterial3Api::class)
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
            TopAppBar(
                title = { Text(stringResource(if (state.isEditMode) R.string.route_editor_title_edit else R.string.route_editor_title_new)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (state.isEditMode && !state.notFound) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.action_delete))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                onFormChange = viewModel::onFormChange,
                onStationQueryChange = viewModel::onStationQueryChange,
                onStationSelected = viewModel::onStationSelected,
                onSave = viewModel::onSave,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.route_delete_title)) },
            text = { Text(stringResource(R.string.route_delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.onDelete()
                    },
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

/** Which end of the Departure Window the time picker is changing. */
private enum class WindowEnd { START, END }

/**
 * Stateless Route form: label, Stations, transfer, travel days, Departure Window and Save.
 * Plain fields call [onFormChange] with how to change the form (applied to the ViewModel's current
 * form, so quick successive events never overwrite each other); the Station fields have their
 * own events because they also drive the search.
 */
@Composable
fun RouteEditorContent(
    state: RouteEditorUiState,
    onFormChange: (change: (RouteForm) -> RouteForm) -> Unit,
    onStationQueryChange: (StationField, String) -> Unit,
    onStationSelected: (StationField, Station) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val form = state.form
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
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (state.stationsUnavailable) {
                    Text(stringResource(R.string.route_stations_unavailable))
                }
                OutlinedTextField(
                    value = form.label,
                    onValueChange = { onFormChange { f -> f.copy(label = it) } },
                    label = { Text(stringResource(R.string.route_label)) },
                    placeholder = { Text(stringResource(R.string.route_label_placeholder)) },
                    isError = state.errors.label != null,
                    supportingText = state.errors.label?.let { { Text(stringResource(it)) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                stationPicker(StationField.FROM, R.string.route_from, form.fromQuery, state.errors.from)
                stationPicker(StationField.TO, R.string.route_to, form.toQuery, state.errors.to)
                // The whole row is one switch for TalkBack and for tapping.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = form.hasTransfer,
                            role = Role.Switch,
                            onValueChange = { onFormChange { f -> f.copy(hasTransfer = it) } },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.route_has_transfer), modifier = Modifier.weight(1f))
                    Switch(checked = form.hasTransfer, onCheckedChange = null)
                }
                if (form.hasTransfer) {
                    stationPicker(StationField.TRANSFER, R.string.route_transfer, form.transferQuery, state.errors.transfer)
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.route_days), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayOfWeek.entries.forEach { day ->
                            val selected = day in form.days
                            FilterChip(
                                selected = selected,
                                onClick = { onFormChange { f -> f.copy(days = if (day in f.days) f.days - day else f.days + day) } },
                                label = { Text(dayName(day)) },
                            )
                        }
                    }
                    state.errors.days?.let { ErrorText(stringResource(it)) }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.route_window), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val startDescription = stringResource(R.string.route_window_start_description, formatTime(form.windowStart))
                        val endDescription = stringResource(R.string.route_window_end_description, formatTime(form.windowEnd))
                        OutlinedButton(
                            onClick = { picking = WindowEnd.START },
                            modifier = Modifier.semantics { contentDescription = startDescription },
                        ) {
                            Text(stringResource(R.string.route_window_start, formatTime(form.windowStart)))
                        }
                        OutlinedButton(
                            onClick = { picking = WindowEnd.END },
                            modifier = Modifier.semantics { contentDescription = endDescription },
                        ) {
                            Text(stringResource(R.string.route_window_end, formatTime(form.windowEnd)))
                        }
                    }
                    state.errors.window?.let { ErrorText(stringResource(it)) }
                }

                FilledTonalButton(
                    onClick = onSave,
                    enabled = !state.stationsUnavailable && !state.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }

    picking?.let { which ->
        OpTijdTimePickerDialog(
            title = stringResource(R.string.route_window),
            initial = if (which == WindowEnd.START) form.windowStart else form.windowEnd,
            onConfirm = { time ->
                onFormChange { f -> if (which == WindowEnd.START) f.copy(windowStart = time) else f.copy(windowEnd = time) }
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

/** A validation message under a group of fields that has no text field to show it in. */
@Composable
private fun ErrorText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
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
            onFormChange = {},
            onStationQueryChange = { _, _ -> },
            onStationSelected = { _, _ -> },
            onSave = {},
        )
    }
}
