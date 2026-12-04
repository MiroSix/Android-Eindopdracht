package be.vives.optijd.domain.risk

import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.domain.model.TripObservation

/** A kind of bad weather that can delay trains (spec 03 step 2). */
enum class WeatherCategory { RAIN, WIND, FROST }

/**
 * Step 2 of the risk engine (spec 03): how many minutes extra delay (Δ) the first train had in the
 * Route's history during a kind of bad weather, compared with good weather.
 */
class WeatherImpactCalculator {

    /** The bad-weather categories of one hour; empty means good weather. A missing value never counts. */
    fun categories(weather: HourlyWeather): Set<WeatherCategory> =
        categories(weather.temperature, weather.precipitation, weather.windGusts)

    /**
     * `Δ = mean(d1 | category) − mean(d1 | good weather)` over the observations with weather data,
     * at least 0. Returns 0 when either group has fewer than 5 observations.
     */
    fun deltaFor(category: WeatherCategory, routeObservations: List<TripObservation>): Double {
        if (sampleSize(category, routeObservations) < MIN_SAMPLES) return 0.0
        val inCategory = withWeather(routeObservations).filter { category in categoriesOf(it) }
        val good = withWeather(routeObservations).filter { categoriesOf(it).isEmpty() }
        val delta = inCategory.map { it.arrivalDelay }.average() - good.map { it.arrivalDelay }.average()
        return delta.coerceAtLeast(0.0)
    }

    /**
     * How many observations Δ of [category] can be based on: the smaller of the [category] group and
     * the good-weather group. Below 5, Δ is 0 ("too little data").
     */
    fun sampleSize(category: WeatherCategory, routeObservations: List<TripObservation>): Int {
        val observations = withWeather(routeObservations)
        return minOf(
            observations.count { category in categoriesOf(it) },
            observations.count { categoriesOf(it).isEmpty() },
        )
    }

    /**
     * The category of [forecast] with the largest Δ and that Δ; (null, 0) without a forecast or
     * without bad weather or without enough history for it. Several kinds of bad weather do not
     * add up: the worst one counts.
     */
    fun weatherShift(forecast: HourlyWeather?, routeObservations: List<TripObservation>): Pair<WeatherCategory?, Double> {
        if (forecast == null) return null to 0.0
        // Only categories with enough history count, so the step never names one it knows too little about.
        val worst = categories(forecast)
            .filter { sampleSize(it, routeObservations) >= MIN_SAMPLES }
            .maxByOrNull { deltaFor(it, routeObservations) } ?: return null to 0.0
        return worst to deltaFor(worst, routeObservations)
    }

    // An observation without any weather value cannot be put in a group.
    private fun withWeather(observations: List<TripObservation>) =
        observations.filter { it.temperature != null || it.precipitation != null || it.windGusts != null }

    private fun categoriesOf(observation: TripObservation) =
        categories(observation.temperature, observation.precipitation, observation.windGusts)

    private fun categories(temperature: Double?, precipitation: Double?, windGusts: Double?): Set<WeatherCategory> =
        buildSet {
            if (precipitation != null && precipitation >= RAIN_MM_PER_HOUR) add(WeatherCategory.RAIN)
            if (windGusts != null && windGusts >= WIND_GUSTS_KMH) add(WeatherCategory.WIND)
            if (temperature != null && temperature <= FROST_CELSIUS) add(WeatherCategory.FROST)
        }

    private companion object {
        const val MIN_SAMPLES = 5
        const val RAIN_MM_PER_HOUR = 0.5
        const val WIND_GUSTS_KMH = 50.0
        const val FROST_CELSIUS = 0.0
    }
}
