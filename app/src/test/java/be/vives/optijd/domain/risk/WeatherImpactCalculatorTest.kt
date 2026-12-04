package be.vives.optijd.domain.risk

import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.domain.risk.RiskTestData.obs
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class WeatherImpactCalculatorTest {

    private val calculator = WeatherImpactCalculator()

    private fun weather(temperature: Double? = 8.0, precipitation: Double? = 0.0, windGusts: Double? = 10.0) =
        HourlyWeather(Instant.EPOCH, temperature, precipitation, windGusts)

    private fun good(d1: Int) = obs(d1 = d1, temperature = 8.0, precipitation = 0.0, windGusts = 10.0)
    private fun rain(d1: Int) = obs(d1 = d1, temperature = 8.0, precipitation = 1.0, windGusts = 10.0)
    private fun wind(d1: Int) = obs(d1 = d1, temperature = 8.0, precipitation = 0.0, windGusts = 60.0)

    @Test
    fun categoryThresholds() {
        assertEquals(emptySet<WeatherCategory>(), calculator.categories(weather(temperature = 0.1, precipitation = 0.49, windGusts = 49.9)))
        assertEquals(setOf(WeatherCategory.RAIN), calculator.categories(weather(precipitation = 0.5)))
        assertEquals(setOf(WeatherCategory.WIND), calculator.categories(weather(windGusts = 50.0)))
        assertEquals(setOf(WeatherCategory.FROST), calculator.categories(weather(temperature = 0.0)))
        // Missing values never make a category.
        assertEquals(emptySet<WeatherCategory>(), calculator.categories(weather(null, null, null)))
    }

    @Test
    fun delta_isMeanDelayInCategoryMinusGoodWeather() {
        // Rain mean (1 + 2 + 2 + 2 + 2) / 5 = 1.8; good weather mean 0.
        val observations = listOf(1, 2, 2, 2, 2).map { rain(it) } + List(5) { good(0) }

        assertEquals(1.8, calculator.deltaFor(WeatherCategory.RAIN, observations), 1e-9)
    }

    @Test
    fun delta_isClampedToZero_whenBadWeatherIsNotWorse() {
        val observations = List(5) { rain(1) } + List(5) { good(3) }

        assertEquals(0.0, calculator.deltaFor(WeatherCategory.RAIN, observations), 1e-9)
    }

    @Test
    fun delta_isZero_withFewerThanFiveInAGroup() {
        val tooFewRain = List(4) { rain(5) } + List(5) { good(0) }
        val tooFewGood = List(5) { rain(5) } + List(4) { good(0) } + List(3) { obs(d1 = 0) } // no weather data

        assertEquals(0.0, calculator.deltaFor(WeatherCategory.RAIN, tooFewRain), 1e-9)
        assertEquals(0.0, calculator.deltaFor(WeatherCategory.RAIN, tooFewGood), 1e-9)
    }

    @Test
    fun weatherShift_takesLargestDeltaOfForecastCategories() {
        // Rain Δ = 2, wind Δ = 4: rain and wind forecast → wind's 4 (not the sum 6).
        val observations = List(5) { rain(2) } + List(5) { wind(4) } + List(5) { good(0) }
        val forecast = weather(precipitation = 3.0, windGusts = 70.0)

        assertEquals(WeatherCategory.WIND to 4.0, calculator.weatherShift(forecast, observations))
    }

    @Test
    fun weatherShift_ignoresCategoryWithTooLittleData() {
        // Rain (first category) has only 3 observations; wind has enough but is not worse (Δ clamped to 0).
        val observations = List(3) { rain(9) } + List(5) { wind(0) } + List(5) { good(0) }
        val forecast = weather(precipitation = 3.0, windGusts = 70.0)

        assertEquals(WeatherCategory.WIND to 0.0, calculator.weatherShift(forecast, observations))
    }

    @Test
    fun weatherShift_withoutForecastOrBadWeather_isZero() {
        val observations = List(5) { rain(2) } + List(5) { good(0) }

        assertEquals(null to 0.0, calculator.weatherShift(null, observations))
        assertEquals(null to 0.0, calculator.weatherShift(weather(), observations))
    }
}
