package be.vives.optijd.data.repository

import be.vives.optijd.data.remote.openmeteo.OpenMeteoApi
import be.vives.optijd.data.remote.openmeteo.toHourlyWeather
import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.domain.model.Station
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

/**
 * [WeatherRepository] on top of Open-Meteo. One request returns yesterday, today and tomorrow,
 * so the hours are cached in memory per (Station, today's date): looking up several Departures
 * at the same Station costs one request per day.
 */
class WeatherRepositoryImpl(private val api: OpenMeteoApi, private val clock: Clock) : WeatherRepository {

    private val cache = ConcurrentHashMap<Pair<String, LocalDate>, List<HourlyWeather>>()

    override suspend fun weatherAt(station: Station, instant: Instant): HourlyWeather? {
        val key = station.id to LocalDate.now(clock.withZone(BRUSSELS))
        // Forget earlier days, so the cache does not keep growing while the app runs.
        cache.keys.removeAll { it.second != key.second }
        // Not getOrPut: the network call is a suspend function, which cannot run inside it.
        val hours = cache[key]
            ?: api.forecast(lat = station.lat, lon = station.lon).toHourlyWeather().also { cache[key] = it }
        // Each entry covers [time, time + 1 h).
        return hours.firstOrNull { !instant.isBefore(it.time) && instant.isBefore(it.time + ONE_HOUR) }
    }

    private companion object {
        val BRUSSELS: ZoneId = ZoneId.of("Europe/Brussels")
        val ONE_HOUR: Duration = Duration.ofHours(1)
    }
}
