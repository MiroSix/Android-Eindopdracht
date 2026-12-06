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

/** One Route: Reliability, live Journeys and the risk breakdown of a tapped Departure. */
@Serializable
data class RouteDetail(val routeId: Long) : NavKey

/** The Log of Trip Observations, the second tab. */
@Serializable
data object Log : NavKey

/** Create a Trip Observation ([observationId] null, optionally for [routeId]) or edit one. */
@Serializable
data class TripObservationEditor(val observationId: Long? = null, val routeId: Long? = null) : NavKey
