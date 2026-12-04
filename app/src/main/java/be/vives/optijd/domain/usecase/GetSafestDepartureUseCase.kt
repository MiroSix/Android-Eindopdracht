package be.vives.optijd.domain.usecase

import be.vives.optijd.domain.model.HourlyWeather
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route
import be.vives.optijd.domain.model.TripObservation
import be.vives.optijd.domain.risk.ChronicLatenessCalculator
import be.vives.optijd.domain.risk.DepartureRisk
import be.vives.optijd.domain.risk.LiveDelayEstimator
import be.vives.optijd.domain.risk.RiskBreakdown
import be.vives.optijd.domain.risk.SkipReason
import be.vives.optijd.domain.risk.StepDetail
import be.vives.optijd.domain.risk.StepResult
import be.vives.optijd.domain.risk.TransferRiskCalculator
import be.vives.optijd.domain.risk.WeatherImpactCalculator
import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlin.math.min

/** The Transfer Risk of every Journey and the Safest Departure among them (null when none has a risk). */
data class SafestDepartureResult(val risks: List<DepartureRisk>, val safest: DepartureRisk?)

/**
 * Combines the four steps of the risk engine (spec 03) into the Transfer Risk of each Journey and
 * picks the Safest Departure. It gets already-loaded data and does no I/O itself.
 */
class GetSafestDepartureUseCase(
    private val transferRisk: TransferRiskCalculator,
    private val weather: WeatherImpactCalculator,
    private val live: LiveDelayEstimator,
    private val chronic: ChronicLatenessCalculator,
    private val clock: Clock,
) {
    /**
     * @param observations all Trip Observations of [route]
     * @param forecast the weather at the departure Station in the hour of a Journey, or null if unknown
     * @param m the minimum transfer time from the settings
     */
    operator fun invoke(
        route: Route,
        journeys: List<Journey>,
        observations: List<TripObservation>,
        forecast: (Journey) -> HourlyWeather?,
        m: Int,
    ): SafestDepartureResult {
        val now = clock.instant()
        val risks = journeys.map { journey ->
            val transferTime = journey.transferTime
            // A Direct Route has no Transfer and therefore no Transfer Risk.
            val breakdown = if (route.isDirect || transferTime == null) null
            else breakdown(journey, observations, forecast(journey), margin = transferTime - m, now = now)
            DepartureRisk(journey, breakdown)
        }
        val safest = risks
            .filter { it.breakdown?.finalRisk != null && !it.journey.isCancelled }
            .minWithOrNull(compareBy({ it.breakdown!!.finalRisk }, { it.journey.scheduledDeparture }))
        return SafestDepartureResult(risks, safest)
    }

    private fun breakdown(
        journey: Journey,
        observations: List<TripObservation>,
        forecast: HourlyWeather?,
        margin: Int,
        now: Instant,
    ): RiskBreakdown {
        val slot = transferRisk.slotObservations(observations, journey.scheduledDeparture)

        // Step 1: history of the hour slot.
        val basic = transferRisk.basicRisk(slot, margin, now = now)

        // Step 2: the same, with the first train shifted by the extra delay bad weather causes.
        val weatherStep = weatherStep(slot, observations, forecast, margin, now)
        val pHist = weatherStep.probabilityOrNull() ?: basic.probabilityOrNull()

        // Step 3: trips that left with about the same delay as this train has now.
        val minutesUntilDeparture = Duration.between(now, journey.scheduledDeparture).seconds / 60.0
        val liveStep = live.estimate(journey.departureDelay, minutesUntilDeparture, observations, margin, now)
        val alpha = ((liveStep as? StepResult.Applied)?.detail as? StepDetail.Live)?.alpha ?: 0.0
        val pLive = liveStep.probabilityOrNull() ?: 0.0

        // Step 4: is this Train late more often than the Route?
        val chronicStep = chronic.calculate(journey.vehicleId, observations)
        val c = ((chronicStep as? StepResult.Applied)?.detail as? StepDetail.Chronic)?.c ?: 0.0

        val finalRisk = when {
            journey.isCancelled -> 1.0
            pHist == null -> null // step 1 skipped: too little data for any prediction
            else -> min(1.0, ((1 - alpha) * pHist + alpha * pLive) * (1 + c))
        }
        return RiskBreakdown(basic, weatherStep, liveStep, chronicStep, finalRisk)
    }

    private fun weatherStep(
        slot: List<TripObservation>,
        observations: List<TripObservation>,
        forecast: HourlyWeather?,
        margin: Int,
        now: Instant,
    ): StepResult {
        if (forecast == null) return StepResult.Skipped(SkipReason.NO_WEATHER_DATA, 0)
        val categories = weather.categories(forecast)
        if (categories.isEmpty()) return StepResult.Skipped(SkipReason.NO_BAD_WEATHER_FORECAST, 0)
        val sampleSize = categories.maxOf { weather.sampleSize(it, observations) }
        if (sampleSize < TransferRiskCalculator.MIN_SAMPLES) return StepResult.Skipped(SkipReason.TOO_LITTLE_DATA, sampleSize)

        val (category, delta) = weather.weatherShift(forecast, observations)
        return when (val shifted = transferRisk.basicRisk(slot, margin, shift = delta, now = now)) {
            is StepResult.Applied -> shifted.copy(detail = StepDetail.Weather(category!!, delta))
            is StepResult.Skipped -> shifted
        }
    }

    private fun StepResult.probabilityOrNull(): Double? = (this as? StepResult.Applied)?.probability

    private val Journey.isCancelled: Boolean get() = cancelled || connectingCancelled
}
