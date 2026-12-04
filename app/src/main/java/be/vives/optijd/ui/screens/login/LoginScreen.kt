package be.vives.optijd.ui.screens.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import be.vives.optijd.R
import be.vives.optijd.ui.components.OpTijdButton
import be.vives.optijd.ui.components.OpTijdTextField
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * Stateful Login / Register screen: connects [LoginViewModel] to [LoginContent] and shows its
 * messages as a Snackbar. Navigation after sign-in is done by the auth gate, not here.
 */
@Composable
fun LoginScreen(viewModel: LoginViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    // Show each message once, then tell the ViewModel so it is not shown again after rotation.
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(resources.getString(it))
            viewModel.onMessageShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = OpTijdTheme.colors.background,
    ) { innerPadding ->
        LoginContent(
            state = state,
            onEmailChange = viewModel::onEmailChange,
            onPasswordChange = viewModel::onPasswordChange,
            onSubmit = viewModel::onSubmit,
            onToggleMode = viewModel::onToggleMode,
            onForgotPassword = viewModel::onForgotPassword,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

/** Stateless Login / Register form: logo, email, password and the three actions. */
@Composable
fun LoginContent(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onToggleMode: () -> Unit,
    onForgotPassword: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpTijdTheme.colors
    val dimens = OpTijdTheme.dimens
    val typography = OpTijdTheme.typography
    val textButtonColors = ButtonDefaults.textButtonColors(contentColor = colors.text)

    // Scrollable + imePadding: on small phones or with large fonts the keyboard must not hide the button.
    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = dimens.contentMaxWidth)
                .fillMaxWidth()
                .padding(dimens.spacingLg),
            verticalArrangement = Arrangement.spacedBy(dimens.spacingLg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // The launcher foreground (train) on the launcher's blue circle.
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = stringResource(R.string.login_logo_description),
                modifier = Modifier
                    .padding(top = dimens.spacingXl)
                    .size(dimens.logoSize)
                    .clip(dimens.pillShape)
                    .background(colors.accentBlue)
                    .border(dimens.borderThick, colors.outline, dimens.pillShape),
            )
            Text(
                text = stringResource(if (state.isRegisterMode) R.string.login_title_register else R.string.login_title_sign_in),
                style = typography.title,
                color = colors.text,
                textAlign = TextAlign.Center,
            )
            OpTijdTextField(
                value = state.email,
                onValueChange = onEmailChange,
                label = stringResource(R.string.login_email),
                modifier = Modifier.fillMaxWidth(),
                errorText = state.emailError?.let { stringResource(it) },
                enabled = !state.isLoading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
            OpTijdTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = stringResource(R.string.login_password),
                modifier = Modifier.fillMaxWidth(),
                errorText = state.passwordError?.let { stringResource(it) },
                enabled = !state.isLoading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                visualTransformation = PasswordVisualTransformation(),
            )
            OpTijdButton(
                text = stringResource(if (state.isRegisterMode) R.string.login_action_register else R.string.login_action_sign_in),
                onClick = onSubmit,
                modifier = Modifier.fillMaxWidth(),
                loading = state.isLoading,
            )
            TextButton(onClick = onToggleMode, enabled = !state.isLoading, colors = textButtonColors) {
                Text(
                    text = stringResource(if (state.isRegisterMode) R.string.login_switch_to_sign_in else R.string.login_switch_to_register),
                    style = typography.label,
                )
            }
            if (!state.isRegisterMode) {
                TextButton(onClick = onForgotPassword, enabled = !state.isLoading, colors = textButtonColors) {
                    Text(text = stringResource(R.string.login_forgot_password), style = typography.label)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginContentPreview() {
    OpTijdTheme {
        LoginContent(
            state = LoginUiState(email = "ann@example", emailError = R.string.login_error_email_invalid),
            onEmailChange = {},
            onPasswordChange = {},
            onSubmit = {},
            onToggleMode = {},
            onForgotPassword = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginContentRegisterLoadingPreview() {
    OpTijdTheme {
        LoginContent(
            state = LoginUiState(email = "ann@example.com", password = "secret1", isRegisterMode = true, isLoading = true),
            onEmailChange = {},
            onPasswordChange = {},
            onSubmit = {},
            onToggleMode = {},
            onForgotPassword = {},
        )
    }
}
