package be.vives.optijd.data.remote.openmeteo

import retrofit2.http.GET
import retrofit2.http.Query

/** Retrofit interface for the Open-Meteo forecast API (https://open-meteo.com/en/docs). */
interface OpenMeteoApi {

    /** Hourly weather for yesterday, today and tomorrow, with times as unix seconds. */
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("hourly") hourly: String = "temperature_2m,precipitation,wind_gusts_10m",
        @Query("timezone") timezone: String = "Europe/Brussels",
        @Query("timeformat") timeformat: String = "unixtime",
        @Query("past_days") pastDays: Int = 1,
        @Query("forecast_days") forecastDays: Int = 2,
    ): ForecastDto
}
