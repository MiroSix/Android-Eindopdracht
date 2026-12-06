package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.R
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * The top bar of every screen (spec 08): background fill, no elevation or divider, the title in
 * the heading font, an optional back arrow and icon actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpTijdTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = OpTijdTheme.colors
    TopAppBar(
        title = {
            Text(text = title, style = OpTijdTheme.typography.heading, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        navigationIcon = {
            if (onBack != null) {
                OpTijdIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack,
                )
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.background,
            scrolledContainerColor = colors.background,
            titleContentColor = colors.text,
            navigationIconContentColor = colors.text,
            actionIconContentColor = colors.text,
        ),
    )
}

@Preview
@Composable
private fun OpTijdTopBarPreview() {
    OpTijdTheme {
        OpTijdTopBar(title = "Naar het werk", onBack = {})
    }
}
