package be.vives.optijd.fake

import be.vives.optijd.data.repository.WeatherRepository
import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.domain.model.Station
import java.io.IOException
import java.time.Instant

/** [WeatherRepository] that returns [weather] for every hour, or throws [error] when set. */
class FakeWeatherRepository(var weather: HourlyWeather? = null) : WeatherRepository {
    var error: IOException? = null

    /** Every (Station, instant) that was asked for, in order. */
    val requests = mutableListOf<Pair<Station, Instant>>()

    override suspend fun weatherAt(station: Station, instant: Instant): HourlyWeather? {
        requests += station to instant
        error?.let { throw it }
        return weather
    }
}
