package be.vives.optijd.ui.screens.routes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.R
import be.vives.optijd.ui.components.ButtonVariant
import be.vives.optijd.ui.components.OpTijdButton
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * TEMPORARY stand-in for My Routes until the screens are built (step 5, spec 04). It only lets
 * the auth gate be tried out: it shows who is signed in and a logout button, which later move to
 * the Settings screen. Replace this whole file with the real Routes screen.
 */
@Composable
fun RoutesScreen(email: String?, onSignOut: () -> Unit, modifier: Modifier = Modifier) {
    val dimens = OpTijdTheme.dimens
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(dimens.spacingLg),
        verticalArrangement = Arrangement.spacedBy(dimens.spacingLg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.signed_in_as, email.orEmpty()),
            style = OpTijdTheme.typography.body,
            color = OpTijdTheme.colors.text,
        )
        OpTijdButton(text = stringResource(R.string.action_sign_out), onClick = onSignOut, variant = ButtonVariant.SECONDARY)
    }
}

@Preview(showBackground = true)
@Composable
private fun RoutesScreenPreview() {
    OpTijdTheme {
        RoutesScreen(email = "ann@example.com", onSignOut = {})
    }
}
