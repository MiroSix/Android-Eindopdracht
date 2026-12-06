package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import be.vives.optijd.R
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * A centred message that fills an empty, error or "no data" area: a large icon, a text and
 * optionally one button. Use [ErrorView] and [LoadingView] for the two common cases.
 */
@Composable
fun StateView(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
        Text(text = message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        if (actionText != null && onAction != null) {
            FilledTonalButton(onClick = onAction) { Text(actionText) }
        }
    }
}

/** Error state with an "Opnieuw proberen" button. */
@Composable
fun ErrorView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.ErrorOutline,
) {
    StateView(
        icon = icon,
        message = message,
        modifier = modifier,
        actionText = stringResource(R.string.action_retry),
        onAction = onRetry,
    )
}

/** Loading state: a centred spinner, announced as "Laden…" by TalkBack. */
@Composable
fun LoadingView(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.loading)
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { contentDescription = description },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StateViewPreview() {
    OpTijdTheme {
        StateView(icon = Icons.Rounded.Train, message = "Nog geen trajecten. Voeg je eerste traject toe.")
    }
}

@Preview(showBackground = true)
@Composable
private fun ErrorViewPreview() {
    OpTijdTheme {
        ErrorView(message = "Kon de vertrektijden niet laden.", onRetry = {})
    }
}
