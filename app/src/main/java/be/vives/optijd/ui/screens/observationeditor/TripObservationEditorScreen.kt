package be.vives.optijd.ui.screens.observationeditor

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import be.vives.optijd.R
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.Station
import be.vives.optijd.ui.components.LoadingView
import be.vives.optijd.ui.components.MessageEffect
import be.vives.optijd.ui.components.OpTijdDatePickerDialog
import be.vives.optijd.ui.components.OpTijdTimePickerDialog
import be.vives.optijd.ui.components.StateView
import be.vives.optijd.ui.components.formatDate
import be.vives.optijd.ui.components.formatTime
import be.vives.optijd.ui.theme.OpTijdTheme
import be.vives.optijd.ui.theme.positiveColor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** Stateful Trip Observation Editor (spec 04 screen 6); [onClose] pops it after a save or delete. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripObservationEditorScreen(viewModel: TripObservationEditorViewModel, onBack: () -> Unit, onClose: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    MessageEffect(state.message, snackbarHostState, viewModel::onMessageShown)

    LaunchedEffect(state.closeEvent) {
        if (state.closeEvent != null) onClose()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (state.isEditMode) R.string.observation_editor_title_edit else R.string.observation_editor_title_new,
                        ),
                    )
                },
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
        TripObservationEditorContent(
            state = state,
            onFormChange = viewModel::onFormChange,
            onSave = viewModel::onSave,
            modifier = Modifier.padding(innerPadding),
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.observation_delete_title)) },
            text = { Text(stringResource(R.string.observation_delete_message)) },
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

/** Which picker dialog is open. */
private enum class Picker { DATE, TIME }

/**
 * Stateless Trip Observation form; the transfer fields only show for a transfer Route. Every field
 * calls [onFormChange] with how to change the form (applied to the ViewModel's current form, so
 * quick successive events never overwrite each other).
 */
@Composable
fun TripObservationEditorContent(
    state: TripObservationEditorUiState,
    onFormChange: (change: (ObservationForm) -> ObservationForm) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val form = state.form
    val errors = state.errors
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }

    when {
        state.isLoading -> {
            LoadingView(modifier)
            return
        }
        state.notFound -> {
            StateView(Icons.Rounded.ErrorOutline, stringResource(R.string.error_observation_not_found), modifier)
            return
        }
        state.routes.isEmpty() -> {
            StateView(Icons.Rounded.Train, stringResource(R.string.observation_no_routes), modifier)
            return
        }
    }

    @Composable
    fun numberField(value: String, onChange: (String) -> Unit, label: Int, error: Int?) = OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(it)) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )

    Box(
        modifier = modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RouteDropdown(
                routes = state.routes,
                selectedRouteId = form.routeId,
                onSelect = { onFormChange { f -> f.copy(routeId = it) } },
                errorText = errors.route?.let { stringResource(it) },
            )
            OutlinedTextField(
                value = form.vehicleId,
                onValueChange = { onFormChange { f -> f.copy(vehicleId = it) } },
                label = { Text(stringResource(R.string.observation_train)) },
                placeholder = { Text(stringResource(R.string.observation_train_placeholder)) },
                isError = errors.vehicleId != null,
                supportingText = errors.vehicleId?.let { { Text(stringResource(it)) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val dateDescription = stringResource(R.string.observation_date_description, formatDate(form.date))
                val timeDescription = stringResource(R.string.observation_time_description, formatTime(form.time))
                OutlinedButton(
                    onClick = { picker = Picker.DATE },
                    modifier = Modifier.semantics { contentDescription = dateDescription },
                ) {
                    Text(formatDate(form.date))
                }
                OutlinedButton(
                    onClick = { picker = Picker.TIME },
                    modifier = Modifier.semantics { contentDescription = timeDescription },
                ) {
                    Text(formatTime(form.time))
                }
            }

            numberField(
                form.departureDelay,
                { onFormChange { f -> f.copy(departureDelay = it) } },
                R.string.observation_departure_delay,
                errors.departureDelay,
            )
            numberField(
                form.arrivalDelay,
                { onFormChange { f -> f.copy(arrivalDelay = it) } },
                if (state.showTransferFields) R.string.observation_arrival_delay_transfer else R.string.observation_arrival_delay,
                errors.arrivalDelay,
            )
            if (state.showTransferFields) {
                numberField(
                    form.connectingDelay,
                    { onFormChange { f -> f.copy(connectingDelay = it) } },
                    R.string.observation_connecting_delay,
                    errors.connectingDelay,
                )
                numberField(
                    form.transferTime,
                    { onFormChange { f -> f.copy(transferTime = it) } },
                    R.string.observation_transfer_time,
                    errors.transferTime,
                )
            }
            OutlinedTextField(
                value = form.platform,
                onValueChange = { onFormChange { f -> f.copy(platform = it) } },
                label = { Text(stringResource(R.string.observation_platform)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            // The whole row is one switch for TalkBack and for tapping.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = form.cancelled,
                        role = Role.Switch,
                        onValueChange = { onFormChange { f -> f.copy(cancelled = it) } },
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.observation_cancelled), modifier = Modifier.weight(1f))
                Switch(checked = form.cancelled, onCheckedChange = null)
            }
            state.missedTransfer?.let { missed ->
                Text(
                    text = stringResource(R.string.observation_missed, stringResource(if (missed) R.string.yes else R.string.no)),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (missed) MaterialTheme.colorScheme.error else positiveColor,
                )
            }
            FilledTonalButton(onClick = onSave, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) {
                if (state.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }

    when (picker) {
        Picker.DATE -> OpTijdDatePickerDialog(
            initial = form.date,
            onConfirm = {
                onFormChange { f -> f.copy(date = it) }
                picker = null
            },
            onDismiss = { picker = null },
        )
        Picker.TIME -> OpTijdTimePickerDialog(
            title = stringResource(R.string.observation_time),
            initial = form.time,
            onConfirm = {
                onFormChange { f -> f.copy(time = it) }
                picker = null
            },
            onDismiss = { picker = null },
        )
        null -> Unit
    }
}

/** The Route field: a read-only text field that opens a menu with the user's Routes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RouteDropdown(routes: List<Route>, selectedRouteId: Long?, onSelect: (Long) -> Unit, errorText: String?) {
    var expanded by remember { mutableStateOf(false) }
    val selected = routes.find { it.id == selectedRouteId }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.label.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.observation_route)) },
            placeholder = { Text(stringResource(R.string.observation_route_placeholder)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            isError = errorText != null,
            supportingText = errorText?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            routes.forEach { route ->
                DropdownMenuItem(
                    text = { Text(route.label) },
                    onClick = {
                        onSelect(route.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TripObservationEditorContentPreview() {
    val route = Route(
        1, "Naar het werk", Station("1", "Brugge", 0.0, 0.0), Station("2", "Antwerpen-Centraal", 0.0, 0.0),
        Station("3", "Gent-Sint-Pieters", 0.0, 0.0), setOf(DayOfWeek.MONDAY), LocalTime.of(7, 0), LocalTime.of(9, 0),
    )
    OpTijdTheme {
        TripObservationEditorContent(
            state = TripObservationEditorUiState(
                isLoading = false,
                routes = listOf(route),
                form = ObservationForm(routeId = 1, vehicleId = "IC1832", date = LocalDate.ofEpochDay(20_423), time = LocalTime.of(7, 42), arrivalDelay = "5", transferTime = "6"),
                showTransferFields = true,
                missedTransfer = true,
            ),
            onFormChange = {},
            onSave = {},
        )
    }
}
