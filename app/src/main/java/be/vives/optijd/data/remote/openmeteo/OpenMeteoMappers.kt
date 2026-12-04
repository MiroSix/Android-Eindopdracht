package be.vives.optijd.data.remote.openmeteo

import be.vives.optijd.domain.model.HourlyWeather
import java.time.Duration
import java.time.Instant

/**
 * Turns Open-Meteo's parallel hourly arrays into one [HourlyWeather] per hour.
 *
 * Open-Meteo reports precipitation (sum) and wind gusts (maximum) of the hour *before* each
 * timestamp, so the entry at 11:00 describes 10:00–11:00. [HourlyWeather.time] is the start of
 * the hour the values describe, so we shift by one hour. (The temperature is the one at the end
 * of that hour, close enough for the risk engine's ≤ 0 °C test.)
 */
fun ForecastDto.toHourlyWeather(): List<HourlyWeather> = hourly.time.mapIndexed { i, seconds ->
    HourlyWeather(
        time = Instant.ofEpochSecond(seconds) - Duration.ofHours(1),
        // getOrNull: a shorter array must not crash the app; the value is then simply unknown.
        temperature = hourly.temperature.getOrNull(i),
        precipitation = hourly.precipitation.getOrNull(i),
        windGusts = hourly.windGusts.getOrNull(i),
    )
}
