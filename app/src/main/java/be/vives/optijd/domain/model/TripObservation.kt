package be.vives.optijd.domain.model

import java.time.Instant

/**
 * How one Journey on a Route actually ran. Delays are whole minutes; the transfer fields are
 * null for a Direct Route. Weather fields are null when no weather was available.
 */
data class TripObservation(
    /** 0 for an observation that has not been saved yet. */
    val id: Long = 0,
    val routeId: Long,
    val vehicleId: String,
    val scheduledDeparture: Instant,
    val departureDelay: Int,
    /** `d1`: first train at the transfer station, or at the destination for a Direct Route. */
    val arrivalDelay: Int,
    /** `d2`: second train at the transfer station. */
    val connectingDepartureDelay: Int?,
    /** `S`: scheduled minutes between arrival and connecting departure. */
    val transferTime: Int?,
    /** Missed Transfer as computed at save time with the margin of that moment (shown in the Log). */
    val missedTransfer: Boolean,
    val cancelled: Boolean,
    val platform: String?,
    val temperature: Double?,
    val precipitation: Double?,
    val windGusts: Double?,
    val recordedAt: Instant,
    val isManual: Boolean,
)
