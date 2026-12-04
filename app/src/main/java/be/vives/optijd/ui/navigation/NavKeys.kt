package be.vives.optijd.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// Navigation 3 destinations (spec 04). @Serializable so rememberNavBackStack can save the back
// stack across rotation and process death. The other destinations are added with their screens.

/** Login / Register screen; shown by the auth gate whenever nobody is signed in. */
@Serializable
data object Login : NavKey

/** My Routes, the first tab. */
@Serializable
data object Routes : NavKey
