package be.vives.optijd.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// Navigation 3 destinations (spec 04). @Serializable so rememberNavBackStack can save the back
// stack across rotation and process death. Ids are passed to the next screen as key arguments.

/** Login / Register screen; shown by the auth gate whenever nobody is signed in. */
@Serializable
data object Login : NavKey

/** My Routes, the first tab. */
@Serializable
data object Routes : NavKey

/** Create a Route ([routeId] null) or edit an existing one. */
@Serializable
data class RouteEditor(val routeId: Long? = null) : NavKey

/** One Route: Reliability and live Journeys. */
@Serializable
data class RouteDetail(val routeId: Long) : NavKey

/**
 * Insights of a Route. [vehicleId] and [scheduledDeparture] (epoch millis) identify the Departure
 * that was tapped on Route Detail; both null when opened from the "Inzichten" button.
 */
@Serializable
data class Insights(
    val routeId: Long,
    val vehicleId: String? = null,
    val scheduledDeparture: Long? = null,
) : NavKey

/** The Log of Trip Observations, the second tab. */
@Serializable
data object Log : NavKey

/** Create a Trip Observation ([observationId] null, optionally for [routeId]) or edit one. */
@Serializable
data class TripObservationEditor(val observationId: Long? = null, val routeId: Long? = null) : NavKey

/** Settings, the third tab. */
@Serializable
data object Settings : NavKey
