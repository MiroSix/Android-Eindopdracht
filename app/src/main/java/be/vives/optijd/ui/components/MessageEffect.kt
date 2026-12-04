package be.vives.optijd.ui.components

import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalResources

/**
 * Shows a ViewModel's one-time [message] as a Snackbar, then calls [onShown] so the ViewModel
 * clears it and it is not shown again after rotation.
 */
@Composable
fun MessageEffect(@StringRes message: Int?, snackbarHostState: SnackbarHostState, onShown: () -> Unit) {
    val resources = LocalResources.current
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(resources.getString(message))
            onShown()
        }
    }
}
