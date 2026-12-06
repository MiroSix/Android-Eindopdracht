package be.vives.optijd.ui.screens.observationeditor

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import be.vives.optijd.R
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.Station
import be.vives.optijd.ui.components.ButtonVariant
import be.vives.optijd.ui.components.ErrorText
import be.vives.optijd.ui.components.ListRow
import be.vives.optijd.ui.components.LoadingView
import be.vives.optijd.ui.components.MessageEffect
import be.vives.optijd.ui.components.OpTijdButton
import be.vives.optijd.ui.components.OpTijdConfirmDialog
import be.vives.optijd.ui.components.OpTijdDatePickerDialog
import be.vives.optijd.ui.components.OpTijdIconButton
import be.vives.optijd.ui.components.OpTijdTextField
import be.vives.optijd.ui.components.OpTijdTimePickerDialog
import be.vives.optijd.ui.components.OpTijdTopBar
import be.vives.optijd.ui.components.StateView
import be.vives.optijd.ui.components.SwitchRow
import be.vives.optijd.ui.components.formatDate
import be.vives.optijd.ui.components.formatTime
import be.vives.optijd.ui.screens.CloseEvent
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** Stateful Trip Observation Editor (spec 04 screen 6); [onClose] pops it after a save or delete. */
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
            OpTijdTopBar(
                title = stringResource(
                    if (state.isEditMode) R.string.observation_editor_title_edit else R.string.observation_editor_title_new,
                ),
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
        TripObservationEditorContent(
            state = state,
            onRouteChange = viewModel::onRouteChange,
            onVehicleIdChange = viewModel::onVehicleIdChange,
            onDateChange = viewModel::onDateChange,
            onTimeChange = viewModel::onTimeChange,
            onDepartureDelayChange = viewModel::onDepartureDelayChange,
            onArrivalDelayChange = viewModel::onArrivalDelayChange,
            onConnectingDelayChange = viewModel::onConnectingDelayChange,
            onTransferTimeChange = viewModel::onTransferTimeChange,
            onPlatformChange = viewModel::onPlatformChange,
            onCancelledChange = viewModel::onCancelledChange,
            onSave = viewModel::onSave,
            modifier = Modifier.padding(innerPadding),
        )
    }

    if (showDeleteDialog) {
        OpTijdConfirmDialog(
            title = stringResource(R.string.observation_delete_title),
            message = stringResource(R.string.observation_delete_message),
            confirmText = stringResource(R.string.action_delete),
            onConfirm = {
                showDeleteDialog = false
                viewModel.onDelete()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

/** Which picker dialog is open. */
private enum class Picker { DATE, TIME }

/** Stateless Trip Observation form; the transfer fields only show for a transfer Route. */
@Composable
fun TripObservationEditorContent(
    state: TripObservationEditorUiState,
    onRouteChange: (Long) -> Unit,
    onVehicleIdChange: (String) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
    onDepartureDelayChange: (String) -> Unit,
    onArrivalDelayChange: (String) -> Unit,
    onConnectingDelayChange: (String) -> Unit,
    onTransferTimeChange: (String) -> Unit,
    onPlatformChange: (String) -> Unit,
    onCancelledChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = OpTijdTheme.dimens
    val colors = OpTijdTheme.colors
    val typography = OpTijdTheme.typography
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
    fun numberField(value: String, onChange: (String) -> Unit, label: Int, error: Int?) = OpTijdTextField(
        value = value,
        onValueChange = onChange,
        label = stringResource(label),
        errorText = error?.let { stringResource(it) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )

    Box(
        modifier = modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.widthIn(max = dimens.contentMaxWidth).fillMaxWidth().padding(dimens.spacingLg),
            verticalArrangement = Arrangement.spacedBy(dimens.spacingLg),
        ) {
            RouteDropdown(
                routes = state.routes,
                selectedRouteId = form.routeId,
                onSelect = onRouteChange,
                errorText = errors.route?.let { stringResource(it) },
            )
            OpTijdTextField(
                value = form.vehicleId,
                onValueChange = onVehicleIdChange,
                label = stringResource(R.string.observation_train),
                placeholder = stringResource(R.string.observation_train_placeholder),
                errorText = errors.vehicleId?.let { stringResource(it) },
                modifier = Modifier.fillMaxWidth(),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(dimens.spacingSm),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingSm),
            ) {
                val dateDescription = stringResource(R.string.observation_date_description, formatDate(form.date))
                val timeDescription = stringResource(R.string.observation_time_description, formatTime(form.time))
                OpTijdButton(
                    text = formatDate(form.date),
                    onClick = { picker = Picker.DATE },
                    variant = ButtonVariant.SECONDARY,
                    modifier = Modifier.semantics { contentDescription = dateDescription },
                )
                OpTijdButton(
                    text = formatTime(form.time),
                    onClick = { picker = Picker.TIME },
                    variant = ButtonVariant.SECONDARY,
                    modifier = Modifier.semantics { contentDescription = timeDescription },
                )
            }

            numberField(form.departureDelay, onDepartureDelayChange, R.string.observation_departure_delay, errors.departureDelay)
            numberField(
                form.arrivalDelay,
                onArrivalDelayChange,
                if (state.showTransferFields) R.string.observation_arrival_delay_transfer else R.string.observation_arrival_delay,
                errors.arrivalDelay,
            )
            if (state.showTransferFields) {
                numberField(form.connectingDelay, onConnectingDelayChange, R.string.observation_connecting_delay, errors.connectingDelay)
                numberField(form.transferTime, onTransferTimeChange, R.string.observation_transfer_time, errors.transferTime)
            }
            OpTijdTextField(
                value = form.platform,
                onValueChange = onPlatformChange,
                label = stringResource(R.string.observation_platform),
                modifier = Modifier.fillMaxWidth(),
            )
            SwitchRow(
                text = stringResource(R.string.observation_cancelled),
                checked = form.cancelled,
                onCheckedChange = onCancelledChange,
            )
            state.missedTransfer?.let { missed ->
                Text(
                    text = stringResource(R.string.observation_missed, stringResource(if (missed) R.string.yes else R.string.no)),
                    style = typography.bodyBold,
                    color = if (missed) colors.negative else colors.positive,
                )
            }
            OpTijdButton(
                text = stringResource(R.string.action_save),
                onClick = onSave,
                loading = state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    when (picker) {
        Picker.DATE -> OpTijdDatePickerDialog(
            initial = form.date,
            onConfirm = {
                onDateChange(it)
                picker = null
            },
            onDismiss = { picker = null },
        )
        Picker.TIME -> OpTijdTimePickerDialog(
            title = stringResource(R.string.observation_time),
            initial = form.time,
            onConfirm = {
                onTimeChange(it)
                picker = null
            },
            onDismiss = { picker = null },
        )
        null -> Unit
    }
}

/** The Route field: a read-only box that opens a menu with the user's Routes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RouteDropdown(routes: List<Route>, selectedRouteId: Long?, onSelect: (Long) -> Unit, errorText: String?) {
    var expanded by remember { mutableStateOf(false) }
    val selected = routes.find { it.id == selectedRouteId }
    Column(verticalArrangement = Arrangement.spacedBy(OpTijdTheme.dimens.spacingSm)) {
        Text(text = stringResource(R.string.observation_route), style = OpTijdTheme.typography.label, color = OpTijdTheme.colors.text)
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            ListRow(
                title = selected?.label ?: stringResource(R.string.observation_route_placeholder),
                trailing = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = OpTijdTheme.colors.background,
            ) {
                routes.forEach { route ->
                    DropdownMenuItem(
                        text = { Text(text = route.label, style = OpTijdTheme.typography.body) },
                        onClick = {
                            onSelect(route.id)
                            expanded = false
                        },
                    )
                }
            }
        }
        errorText?.let { ErrorText(it) }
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
            onRouteChange = {},
            onVehicleIdChange = {},
            onDateChange = {},
            onTimeChange = {},
            onDepartureDelayChange = {},
            onArrivalDelayChange = {},
            onConnectingDelayChange = {},
            onTransferTimeChange = {},
            onPlatformChange = {},
            onCancelledChange = {},
            onSave = {},
        )
    }
}
