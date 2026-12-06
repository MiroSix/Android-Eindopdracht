package be.vives.optijd.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
)

/**
 * The bottom bar with the two tabs (spec 04): a filled icon for the selected tab and outlined
 * icons for the other, so colour is not the only signal.
 */
@Composable
fun OpTijdBottomBar(selectedTab: NavKey, onTabSelected: (NavKey) -> Unit) {
    NavigationBar {
        tabs.forEach { tab ->
            val selected = tab.root == selectedTab
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(tab.root) },
                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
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
