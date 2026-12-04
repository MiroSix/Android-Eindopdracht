package be.vives.optijd.domain.model

import java.time.Duration
import java.time.Instant

/**
 * One live travel option for a Route: one train (Direct Route) or two trains with a Transfer.
 * Kept in memory only, never stored (ADR 0001). Delays are whole minutes. The `connecting…`
 * fields describe the second train and are null for a Direct Route.
 */
data class Journey(
    val vehicleId: String,
    val scheduledDeparture: Instant,
    val departureDelay: Int,
    val platform: String?,
    val cancelled: Boolean,
    /** `d1`: first train at the transfer station, or at the destination for a Direct Route. */
    val arrivalDelay: Int,
    val arrivalAtTransfer: Instant? = null,
    val connectingVehicleId: String? = null,
    val connectingDeparture: Instant? = null,
    /** `d2`: second train at the transfer station. */
    val connectingDepartureDelay: Int? = null,
    val connectingCancelled: Boolean = false,
) {
    /** `S`: scheduled minutes between arrival at and departure from the transfer station. */
    val transferTime: Int?
        get() = if (arrivalAtTransfer == null || connectingDeparture == null) null
        else Duration.between(arrivalAtTransfer, connectingDeparture).toMinutes().toInt()
}
