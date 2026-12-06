package be.vives.optijd.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import be.vives.optijd.BuildConfig
import be.vives.optijd.R
import be.vives.optijd.ui.components.ButtonVariant
import be.vives.optijd.ui.components.LoadingView
import be.vives.optijd.ui.components.OpTijdButton
import be.vives.optijd.ui.components.OpTijdCard
import be.vives.optijd.ui.components.OpTijdSlider
import be.vives.optijd.ui.components.SwitchRow
import be.vives.optijd.ui.components.OpTijdTopBar
import be.vives.optijd.ui.theme.OpTijdTheme
import kotlin.math.roundToInt

/** Stateful Settings screen (spec 04 screen 8). */
@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { OpTijdTopBar(title = stringResource(R.string.settings_title)) },
        containerColor = OpTijdTheme.colors.background,
    ) { innerPadding ->
        SettingsContent(
            state = state,
            versionName = BuildConfig.VERSION_NAME,
            onMinTransferChange = viewModel::onMinTransferChange,
            onAutoLoggingChange = viewModel::onAutoLoggingChange,
            onSignOut = viewModel::onSignOut,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

/** Stateless Settings: minimum transfer time slider, auto-logging switch, account with logout, app version. */
@Composable
fun SettingsContent(
    state: SettingsUiState,
    versionName: String,
    onMinTransferChange: (Int) -> Unit,
    onAutoLoggingChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = OpTijdTheme.dimens
    val colors = OpTijdTheme.colors
    val typography = OpTijdTheme.typography
    if (state.isLoading) {
        LoadingView(modifier)
        return
    }
    // The slider moves smoothly with this local value; it is stored only when the drag ends.
    var sliderValue by remember(state.minTransferMinutes) { mutableFloatStateOf(state.minTransferMinutes.toFloat()) }

    Box(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.widthIn(max = dimens.contentMaxWidth).fillMaxWidth().padding(dimens.spacingLg),
            verticalArrangement = Arrangement.spacedBy(dimens.spacingLg),
        ) {
            OpTijdCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.settings_min_transfer),
                        style = typography.bodyBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(text = stringResource(R.string.minutes_value, sliderValue.roundToInt()), style = typography.heading)
                }
                OpTijdSlider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    valueRange = 0f..10f,
                    steps = 9, // 0, 1, …, 10: nine values between the two ends
                    onValueChangeFinished = { onMinTransferChange(sliderValue.roundToInt()) },
                )
                Text(text = stringResource(R.string.settings_min_transfer_hint), style = typography.caption, color = colors.textSecondary)
            }
            OpTijdCard {
                SwitchRow(
                    text = stringResource(R.string.settings_auto_logging),
                    checked = state.autoLoggingEnabled,
                    onCheckedChange = onAutoLoggingChange,
                )
                Text(text = stringResource(R.string.settings_auto_logging_hint), style = typography.caption, color = colors.textSecondary)
            }
            OpTijdCard {
                Text(text = stringResource(R.string.settings_account), style = typography.heading)
                Text(text = stringResource(R.string.signed_in_as, state.email.orEmpty()), style = typography.body)
                OpTijdButton(
                    text = stringResource(R.string.action_sign_out),
                    onClick = onSignOut,
                    variant = ButtonVariant.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = stringResource(R.string.settings_version, versionName),
                style = typography.caption,
                color = colors.textSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsContentPreview() {
    OpTijdTheme {
        SettingsContent(
            state = SettingsUiState(isLoading = false, minTransferMinutes = 2, autoLoggingEnabled = true, email = "ann@example.com"),
            versionName = "1.0",
            onMinTransferChange = {},
            onAutoLoggingChange = {},
            onSignOut = {},
        )
    }
}
