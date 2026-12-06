package be.vives.optijd.domain.usecase

import be.vives.optijd.data.auth.AuthRepository
import be.vives.optijd.data.repository.JourneyRepository
import be.vives.optijd.data.repository.RouteRepository
import be.vives.optijd.data.repository.TripObservationRepository
import be.vives.optijd.data.repository.WeatherRepository
import be.vives.optijd.data.settings.SettingsRepository
import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.TripObservation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * What one run of [RecordTripObservationsUseCase] went through: the error of every Route that
 * failed (for the worker's log), and whether the worker should retry because the network failed
 * for every Route it tried.
 */
data class RecordResult(val failures: List<Exception>, val retry: Boolean)

/**
 * Background logging (spec 06): records a Trip Observation for every Journey in the Departure
 * Window of each Route of the signed-in user, for yesterday and today, once all those trains have
 * arrived (ADR 0002). Called by the TripLoggingWorker every hour.
 */
class RecordTripObservationsUseCase(
    private val authRepository: AuthRepository,
    private val routeRepository: RouteRepository,
    private val tripObservationRepository: TripObservationRepository,
    private val journeyRepository: JourneyRepository,
    private val weatherRepository: WeatherRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(): RecordResult {
        val userId = authRepository.currentUserId.first() ?: return RecordResult(emptyList(), retry = false)
        val minTransfer = settingsRepository.settings.first().minTransferMinutes
        val now = clock.instant()
        val today = now.atZone(BRUSSELS).toLocalDate()

        val failures = mutableListOf<Exception>()
        var routesTried = 0
        for (route in routeRepository.getRoutes(userId)) {
            val dates = datesToLog(route, today, now)
            if (dates.isEmpty()) continue
            routesTried++
            try {
                // Yesterday before today: a failure stops this Route, so lastLoggedDate never
                // jumps over a day that was not logged, and that day is tried again next run.
                for (date in dates) {
                    val journeys = journeysInWindow(route, date)
                    val weather = weatherFor(route, journeys)
                    tripObservationRepository.insertAll(journeys.mapIndexed { i, journey ->
                        journey.toObservation(route.id, minTransfer, weather[i], now)
                    })
                    routeRepository.setLastLoggedDate(route.id, date)
                }
            } catch (e: CancellationException) {
                // WorkManager stopped the worker: do not treat that as a failed Route.
                throw e
            } catch (e: Exception) {
                failures += e
            }
        }
        val allNetworkErrors = routesTried > 0 && failures.size == routesTried && failures.all { it is IOException }
        return RecordResult(failures, retry = allNetworkErrors)
    }

    /** Yesterday and/or today, when it is a travel day, not logged yet and every train has arrived. */
    private fun datesToLog(route: Route, today: LocalDate, now: Instant): List<LocalDate> =
        listOf(today.minusDays(1), today).filter { date ->
            val lastLogged = route.lastLoggedDate
            date.dayOfWeek in route.travelDays &&
                (lastLogged == null || date.isAfter(lastLogged)) &&
                !instant(date, route.windowEnd).plus(ARRIVAL_MARGIN).isAfter(now)
        }

    /**
     * iRail returns 6 Journeys per request, so this pages: the next request starts one minute after
     * the last Journey, until a Journey departs at or after windowEnd or [MAX_REQUESTS] were made.
     * An empty page also stops (nothing to continue from).
     */
    private suspend fun journeysInWindow(route: Route, date: LocalDate): List<Journey> {
        val start = instant(date, route.windowStart)
        val end = instant(date, route.windowEnd)
        val found = mutableListOf<Journey>()
        var from = start
        for (request in 1..MAX_REQUESTS) {
            // Waiting before every request keeps the worker under iRail's 3 requests per second.
            delay(REQUEST_INTERVAL_MILLIS)
            val page = journeyRepository.journeysFrom(route, from)
            found += page
            val last = page.maxOfOrNull { it.scheduledDeparture } ?: break
            if (!last.isBefore(end)) break
            from = last.plus(ONE_MINUTE)
        }
        return found.filter { !it.scheduledDeparture.isBefore(start) && !it.scheduledDeparture.isAfter(end) }
    }

    /**
     * The weather at the departure Station in the hour of each Journey, in the same order. The
     * WeatherRepository caches one Open-Meteo answer per Station and day, so this is one request per
     * Route and date. Weather is a nice-to-have: after a failure the Journeys are logged without it,
     * and no further requests are made.
     */
    private suspend fun weatherFor(route: Route, journeys: List<Journey>): List<HourlyWeather?> {
        var failed = false
        return journeys.map { journey ->
            if (failed) return@map null
            try {
                weatherRepository.weatherAt(route.from, journey.scheduledDeparture)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failed = true
                null
            }
        }
    }

    private fun Journey.toObservation(routeId: Long, minTransfer: Int, weather: HourlyWeather?, now: Instant): TripObservation {
        val cancelledEither = cancelled || connectingCancelled
        val s = transferTime
        val d2 = connectingDepartureDelay
        return TripObservation(
            routeId = routeId,
            vehicleId = vehicleId,
            scheduledDeparture = scheduledDeparture,
            departureDelay = departureDelay,
            arrivalDelay = arrivalDelay,
            connectingDepartureDelay = d2,
            transferTime = s,
            // Missed Transfer (spec 01): cancelled, or d1 − d2 > S − m. Always false for a Direct Route.
            missedTransfer = s != null && d2 != null && (cancelledEither || arrivalDelay - d2 > s - minTransfer),
            cancelled = cancelledEither,
            platform = platform,
            temperature = weather?.temperature,
            precipitation = weather?.precipitation,
            windGusts = weather?.windGusts,
            recordedAt = now,
            isManual = false,
        )
    }

    private fun instant(date: LocalDate, time: LocalTime): Instant = date.atTime(time).atZone(BRUSSELS).toInstant()

    private companion object {
        val BRUSSELS: ZoneId = ZoneId.of("Europe/Brussels")

        /** Waiting until windowEnd + 2 h means every train of the window has arrived. */
        val ARRIVAL_MARGIN: Duration = Duration.ofHours(2)
        val ONE_MINUTE: Duration = Duration.ofMinutes(1)
        const val MAX_REQUESTS = 5
        const val REQUEST_INTERVAL_MILLIS = 400L
    }
}
