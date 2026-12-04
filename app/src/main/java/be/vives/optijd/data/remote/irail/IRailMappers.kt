package be.vives.optijd.data.remote.irail

import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Station
import java.time.Instant

// Conversions from iRail DTOs to domain models. iRail sends everything as strings:
// times are epoch seconds, delays are seconds (converted to whole minutes), "1" means cancelled.
// A connection with an unusable time or without a train name maps to null and is skipped, so one
// odd entry does not break the whole list.

private fun String.toInstantOrNull(): Instant? = toLongOrNull()?.let(Instant::ofEpochSecond)

/** Seconds → whole minutes, rounded down (a delay of 90 s counts as 1 minute). */
private fun String.delayMinutes(): Int = (toIntOrNull() ?: 0) / 60

private fun String.isCancelled(): Boolean = this == "1"

/** "IC 1832" → "IC1832". */
private fun ConnectionStopDto.vehicleIdOrNull(): String? = vehicleinfo?.shortname?.replace(" ", "")

/** iRail sends "" or "?" when the platform is not known yet. */
private fun String?.platformOrNull(): String? = this?.takeIf { it.isNotBlank() && it != "?" }

/** A connection without transfers as a Journey of one train, or null if its data is unusable. */
fun ConnectionDto.toDirectJourneyOrNull(): Journey? = Journey(
    vehicleId = departure.vehicleIdOrNull() ?: return null,
    scheduledDeparture = departure.time.toInstantOrNull() ?: return null,
    departureDelay = departure.delay.delayMinutes(),
    platform = departure.platform.platformOrNull(),
    cancelled = departure.canceled.isCancelled(),
    arrivalDelay = arrival.delay.delayMinutes(),
)

/**
 * A connection with one Transfer as a Journey of two trains, or null if it does not have
 * exactly one via at [transferStationId] (another iRail route that does not fit the Route)
 * or its data is unusable.
 */
fun ConnectionDto.toTransferJourneyOrNull(transferStationId: String): Journey? {
    val via = vias?.via?.singleOrNull() ?: return null
    if (via.stationinfo?.id != transferStationId) return null
    return Journey(
        vehicleId = departure.vehicleIdOrNull() ?: return null,
        scheduledDeparture = departure.time.toInstantOrNull() ?: return null,
        departureDelay = departure.delay.delayMinutes(),
        platform = departure.platform.platformOrNull(),
        cancelled = departure.canceled.isCancelled(),
        arrivalDelay = via.arrival.delay.delayMinutes(),
        arrivalAtTransfer = via.arrival.time.toInstantOrNull() ?: return null,
        connectingVehicleId = via.departure.vehicleIdOrNull() ?: return null,
        connectingDeparture = via.departure.time.toInstantOrNull() ?: return null,
        connectingDepartureDelay = via.departure.delay.delayMinutes(),
        connectingCancelled = via.departure.canceled.isCancelled(),
    )
}

/** A station, or null if iRail sent coordinates that are not numbers (then it is skipped). */
fun StationDto.toStationOrNull(): Station? {
    val lat = locationY.toDoubleOrNull() ?: return null
    val lon = locationX.toDoubleOrNull() ?: return null
    return Station(id = id, name = name, lat = lat, lon = lon)
}
