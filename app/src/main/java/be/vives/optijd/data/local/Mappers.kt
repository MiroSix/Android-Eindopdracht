package be.vives.optijd.data.local

import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.Station
import be.vives.optijd.domain.model.TripObservation
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

// Conversions between Room entities and domain models, so Room types never leave the data layer.

fun StationEntity.toDomain() = Station(id = id, name = name, lat = lat, lon = lon)

fun Station.toEntity() = StationEntity(id = id, name = name, lat = lat, lon = lon)

fun RouteWithStations.toDomain() = Route(
    id = route.id,
    label = route.label,
    from = from.toDomain(),
    to = to.toDomain(),
    transfer = transfer?.toDomain(),
    // Bit 0 = Monday (DayOfWeek.value 1) … bit 6 = Sunday (value 7).
    travelDays = DayOfWeek.entries.filter { route.travelDays and (1 shl (it.value - 1)) != 0 }.toSet(),
    windowStart = LocalTime.ofSecondOfDay(route.windowStartMinute * 60L),
    windowEnd = LocalTime.ofSecondOfDay(route.windowEndMinute * 60L),
    lastLoggedDate = route.lastLoggedDate?.let(LocalDate::ofEpochDay),
)

/** [userId] is passed separately because the domain Route does not know its owner. */
fun Route.toEntity(userId: String) = RouteEntity(
    id = id,
    userId = userId,
    fromStationId = from.id,
    toStationId = to.id,
    transferStationId = transfer?.id,
    label = label,
    travelDays = travelDays.sumOf { 1 shl (it.value - 1) },
    windowStartMinute = windowStart.hour * 60 + windowStart.minute,
    windowEndMinute = windowEnd.hour * 60 + windowEnd.minute,
    lastLoggedDate = lastLoggedDate?.toEpochDay(),
)

fun TripObservationEntity.toDomain() = TripObservation(
    id = id,
    routeId = routeId,
    vehicleId = vehicleId,
    scheduledDeparture = Instant.ofEpochMilli(scheduledDeparture),
    departureDelay = departureDelay,
    arrivalDelay = arrivalDelay,
    connectingDepartureDelay = connectingDepartureDelay,
    transferTime = transferTime,
    missedTransfer = missedTransfer,
    cancelled = cancelled,
    platform = platform,
    temperature = temperature,
    precipitation = precipitation,
    windGusts = windGusts,
    recordedAt = Instant.ofEpochMilli(recordedAt),
    isManual = isManual,
)

fun TripObservation.toEntity() = TripObservationEntity(
    id = id,
    routeId = routeId,
    vehicleId = vehicleId,
    scheduledDeparture = scheduledDeparture.toEpochMilli(),
    departureDelay = departureDelay,
    arrivalDelay = arrivalDelay,
    connectingDepartureDelay = connectingDepartureDelay,
    transferTime = transferTime,
    missedTransfer = missedTransfer,
    cancelled = cancelled,
    platform = platform,
    temperature = temperature,
    precipitation = precipitation,
    windGusts = windGusts,
    recordedAt = recordedAt.toEpochMilli(),
    isManual = isManual,
)
