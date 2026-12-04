package be.vives.optijd.data.local

/** Shared fixtures for the DAO tests. */
object TestData {
    val brugge = StationEntity("BE.NMBS.008891009", "Brugge", 51.197226, 3.216726)
    val gent = StationEntity("BE.NMBS.008892007", "Gent-Sint-Pieters", 51.035896, 3.710675)
    val brussel = StationEntity("BE.NMBS.008813003", "Brussel-Centraal", 50.845658, 4.356801)

    fun route(userId: String, label: String = "Naar het werk", transferStationId: String? = gent.id) =
        RouteEntity(
            userId = userId,
            fromStationId = brugge.id,
            toStationId = brussel.id,
            transferStationId = transferStationId,
            label = label,
            travelDays = 0b0011111,
            windowStartMinute = 7 * 60,
            windowEndMinute = 9 * 60,
        )

    fun observation(routeId: Long, vehicleId: String = "IC1832", scheduledDeparture: Long = 1_733_300_520_000) =
        TripObservationEntity(
            routeId = routeId,
            vehicleId = vehicleId,
            scheduledDeparture = scheduledDeparture,
            departureDelay = 0,
            arrivalDelay = 3,
            connectingDepartureDelay = 0,
            transferTime = 5,
            missedTransfer = false,
            cancelled = false,
            platform = "4",
            temperature = null,
            precipitation = null,
            windGusts = null,
            recordedAt = 1_733_310_000_000,
            isManual = false,
        )
}
