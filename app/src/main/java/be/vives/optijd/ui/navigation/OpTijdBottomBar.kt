package be.vives.optijd.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.NavKey
import be.vives.optijd.R
import be.vives.optijd.ui.theme.OpTijdTheme

/** A bottom-bar tab: its root destination, label and filled (selected) / outlined icon. */
private data class Tab(val root: NavKey, val label: Int, val selectedIcon: ImageVector, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes, R.string.tab_routes, Icons.Rounded.Train, Icons.Outlined.Train),
    Tab(Log, R.string.tab_log, Icons.Rounded.Book, Icons.Outlined.Book),
    Tab(Settings, R.string.tab_settings, Icons.Rounded.Settings, Icons.Outlined.Settings),
)

/**
 * The bottom bar with the three tabs (spec 04 / 08): a thick line on top, filled icon for the
 * selected tab and outlined icons for the others, so colour is not the only signal.
 */
@Composable
fun OpTijdBottomBar(selectedTab: NavKey, onTabSelected: (NavKey) -> Unit) {
    val colors = OpTijdTheme.colors
    val dimens = OpTijdTheme.dimens
    NavigationBar(
        containerColor = colors.background,
        tonalElevation = dimens.none,
        // Drawn after the content: the bar paints its own background, which would hide a line drawn behind it.
        modifier = Modifier.drawWithContent {
            drawContent()
            val stroke = dimens.borderThick.toPx()
            drawLine(colors.outline, Offset(0f, stroke / 2), Offset(size.width, stroke / 2), stroke)
        },
    ) {
        tabs.forEach { tab ->
            val selected = tab.root == selectedTab
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(tab.root) },
                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                label = { Text(text = stringResource(tab.label), style = OpTijdTheme.typography.tabLabel) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.onAccent,
                    selectedTextColor = colors.text,
                    indicatorColor = colors.accentBlue,
                    unselectedIconColor = colors.textSecondary,
                    unselectedTextColor = colors.textSecondary,
                ),
            )
        }
    }
}

@Preview
@Composable
private fun OpTijdBottomBarPreview() {
    OpTijdTheme {
        OpTijdBottomBar(selectedTab = Routes, onTabSelected = {})
    }
}
