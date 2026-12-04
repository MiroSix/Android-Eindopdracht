package be.vives.optijd.data.local

import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.Station
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class MappersTest {

    private val gent = StationEntity("BE.NMBS.008892007", "Gent-Sint-Pieters", 51.035896, 3.710675)
    private val brugge = StationEntity("BE.NMBS.008891009", "Brugge", 51.197226, 3.216726)

    @Test
    fun routeToDomain_decodesTravelDaysWindowAndLastLoggedDate() {
        val stored = RouteWithStations(
            route = RouteEntity(
                id = 7,
                userId = "uid-a",
                fromStationId = brugge.id,
                toStationId = gent.id,
                transferStationId = null,
                label = "Naar het werk",
                travelDays = 0b0011111, // Monday..Friday
                windowStartMinute = 7 * 60,
                windowEndMinute = 9 * 60 + 30,
                lastLoggedDate = 20_000, // 2024-10-04
            ),
            from = brugge,
            to = gent,
            transfer = null,
        )

        val route = stored.toDomain()

        assertEquals(7L, route.id)
        assertEquals("Naar het werk", route.label)
        assertEquals("Brugge", route.from.name)
        assertEquals("Gent-Sint-Pieters", route.to.name)
        assertNull(route.transfer)
        assertEquals(
            setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
            route.travelDays,
        )
        assertEquals(LocalTime.of(7, 0), route.windowStart)
        assertEquals(LocalTime.of(9, 30), route.windowEnd)
        assertEquals(LocalDate.of(2024, 10, 4), route.lastLoggedDate)
    }

    @Test
    fun routeToEntity_encodesTravelDaysAsBitmaskAndKeepsOwner() {
        val route = Route(
            id = 3,
            label = "Weekend",
            from = gent.toDomain(),
            to = brugge.toDomain(),
            transfer = Station("BE.NMBS.008821006", "Antwerpen-Centraal", 51.2172, 4.421101),
            travelDays = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
            windowStart = LocalTime.of(16, 45),
            windowEnd = LocalTime.of(18, 0),
            lastLoggedDate = LocalDate.of(2024, 10, 4),
        )

        val entity = route.toEntity(userId = "uid-b")

        assertEquals(
            RouteEntity(
                id = 3,
                userId = "uid-b",
                fromStationId = gent.id,
                toStationId = brugge.id,
                transferStationId = "BE.NMBS.008821006",
                label = "Weekend",
                travelDays = 0b1100000, // bits 5 and 6
                windowStartMinute = 1005,
                windowEndMinute = 1080,
                lastLoggedDate = 20_000,
            ),
            entity,
        )
    }

    @Test
    fun tripObservation_mapsEpochMillisToInstantAndBack() {
        val entity = TripObservationEntity(
            id = 11,
            routeId = 3,
            vehicleId = "IC1832",
            scheduledDeparture = 1_733_300_520_000, // 2024-12-04T08:22:00Z
            departureDelay = 2,
            arrivalDelay = 5,
            connectingDepartureDelay = 1,
            transferTime = 4,
            missedTransfer = false,
            cancelled = false,
            platform = "3",
            temperature = 4.5,
            precipitation = 0.2,
            windGusts = 31.0,
            recordedAt = 1_733_310_000_000,
            isManual = true,
        )

        val observation = entity.toDomain()

        assertEquals(Instant.parse("2024-12-04T08:22:00Z"), observation.scheduledDeparture)
        assertEquals(Instant.parse("2024-12-04T11:00:00Z"), observation.recordedAt)
        assertEquals(1, observation.connectingDepartureDelay)
        assertEquals(entity, observation.toEntity())
    }
}
