package be.vives.optijd.domain.risk

import be.vives.optijd.domain.model.TripObservation
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Builds Trip Observations for the risk engine tests; only the fields the engine reads matter. */
object RiskTestData {
    private val brussels: ZoneId = ZoneId.of("Europe/Brussels")

    /** "Now" in the worked example: 4 December 2026, 07:12 in Brussels. */
    val now: Instant = brussels("2026-12-04T07:12")

    /** A local Brussels date-time such as "2026-12-04T07:42" as an [Instant]. */
    fun brussels(localDateTime: String): Instant = LocalDateTime.parse(localDateTime).atZone(brussels).toInstant()

    fun obs(
        d1: Int = 0,
        d2: Int? = 0,
        departureDelay: Int = 0,
        cancelled: Boolean = false,
        vehicleId: String = "IC1832",
        scheduledDeparture: Instant = brussels("2026-12-01T07:42"),
        temperature: Double? = null,
        precipitation: Double? = null,
        windGusts: Double? = null,
    ) = TripObservation(
        routeId = 1,
        vehicleId = vehicleId,
        scheduledDeparture = scheduledDeparture,
        departureDelay = departureDelay,
        arrivalDelay = d1,
        connectingDepartureDelay = d2,
        transferTime = 6,
        missedTransfer = false,
        cancelled = cancelled,
        platform = null,
        temperature = temperature,
        precipitation = precipitation,
        windGusts = windGusts,
        recordedAt = scheduledDeparture,
        isManual = false,
    )
}
