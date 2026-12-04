package be.vives.optijd.domain.model

import java.time.Instant

/**
 * The weather of one hour at a Station, from [time] to [time] + 1 h. A value is null when Open-Meteo has
 * no data for it.
 */
data class HourlyWeather(
    val time: Instant,
    /** °C */
    val temperature: Double?,
    /** mm in that hour */
    val precipitation: Double?,
    /** km/h */
    val windGusts: Double?,
)
