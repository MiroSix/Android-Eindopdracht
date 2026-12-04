package be.vives.optijd.data.remote.openmeteo

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** Response of Open-Meteo `/v1/forecast` (only the fields the app uses). */
@JsonClass(generateAdapter = true)
data class ForecastDto(val hourly: HourlyDto)

/**
 * Parallel arrays: index i of every list belongs to `time[i]` (unix seconds). Open-Meteo sends
 * null for a value it does not have, hence the nullable elements.
 */
@JsonClass(generateAdapter = true)
data class HourlyDto(
    val time: List<Long>,
    @Json(name = "temperature_2m") val temperature: List<Double?>,
    val precipitation: List<Double?>,
    @Json(name = "wind_gusts_10m") val windGusts: List<Double?>,
)
