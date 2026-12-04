package be.vives.optijd.data.repository

import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.domain.model.Station
import java.time.Instant

/** Hourly weather (past day and forecast) at a Station, from Open-Meteo. */
interface WeatherRepository {
    /** The weather of the hour containing [instant], or null if Open-Meteo has none; throws on a network error. */
    suspend fun weatherAt(station: Station, instant: Instant): HourlyWeather?
}
