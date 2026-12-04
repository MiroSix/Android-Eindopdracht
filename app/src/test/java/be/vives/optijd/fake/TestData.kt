package be.vives.optijd.fake

import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.Station
import be.vives.optijd.domain.model.TripObservation
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

/** Shared sample data for ViewModel tests. */
object TestData {
    val brugge = Station("BE.NMBS.008891009", "Brugge", 51.197, 3.216)
    val gent = Station("BE.NMBS.008892007", "Gent-Sint-Pieters", 51.035, 3.710)
    val antwerpen = Station("BE.NMBS.008821006", "Antwerpen-Centraal", 51.217, 4.421)

    fun route(
        label: String = "Naar het werk",
        transfer: Station? = gent,
    ) = Route(
        label = label,
        from = brugge,
        to = antwerpen,
        transfer = transfer,
        travelDays = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY),
        windowStart = LocalTime.of(7, 0),
        windowEnd = LocalTime.of(9, 0),
    )

    fun observation(
        routeId: Long,
        arrivalDelay: Int = 0,
        scheduledDeparture: Instant = Instant.parse("2026-12-01T06:42:00Z"),
        vehicleId: String = "IC1832",
    ) = TripObservation(
        routeId = routeId,
        vehicleId = vehicleId,
        scheduledDeparture = scheduledDeparture,
        departureDelay = 0,
        arrivalDelay = arrivalDelay,
        connectingDepartureDelay = 0,
        transferTime = 6,
        missedTransfer = false,
        cancelled = false,
        platform = "3",
        temperature = null,
        precipitation = null,
        windGusts = null,
        recordedAt = scheduledDeparture,
        isManual = false,
    )

    fun journey(vehicleId: String = "IC1832", departure: String = "2026-12-04T06:42:00Z") = Journey(
        vehicleId = vehicleId,
        scheduledDeparture = Instant.parse(departure),
        departureDelay = 3,
        platform = "5",
        cancelled = false,
        arrivalDelay = 3,
    )
}
