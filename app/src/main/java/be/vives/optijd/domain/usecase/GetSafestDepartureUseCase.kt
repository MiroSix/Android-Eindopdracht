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
    private val live: LiveDelayEstimator,
    private val clock: Clock,
) {
    /**
     * @param observations all Trip Observations of [route]
     * @param forecast the weather at the departure Station in the hour of a Journey, or null if unknown
     * @param m the minimum transfer time ([be.vives.optijd.domain.model.MIN_TRANSFER_MINUTES])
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

        // Step 2: the same, with the first train shifted by the extra delay Δ bad weather causes.
        val (weatherCategory, delta) = WeatherImpactCalculator.weatherShift(forecast, observations)
        val weatherStep = weatherStep(slot, observations, forecast, delta, margin, now)
        val pHist = weatherStep.probability ?: basic.probability

        // Step 3: trips that left with about the same delay as this train has now.
        val liveStep = live.estimate(journey.departureDelay, observations, margin, now)
        val minutesUntilDeparture = Duration.between(now, journey.scheduledDeparture).seconds / 60.0
        val alpha = if (liveStep.probability != null) live.alpha(minutesUntilDeparture) else 0.0
        val pLive = liveStep.probability ?: 0.0

        // Step 4: is this Train late more often than the Route?
        val chronicStep = ChronicLatenessCalculator.calculate(journey.vehicleId, observations)
        val routeLateShare = ChronicLatenessCalculator.lateShare(observations)
        val c = chronicStep.probability?.let { pTrain -> ChronicLatenessCalculator.c(pTrain, routeLateShare) } ?: 0.0

        val finalRisk = when {
            journey.isCancelled -> 1.0
            pHist == null -> null // step 1 skipped: too little data for any prediction
            else -> min(1.0, ((1 - alpha) * pHist + alpha * pLive) * (1 + c))
        }
        return RiskBreakdown(
            basic = basic,
            margin = margin,
            weather = weatherStep,
            weatherCategory = weatherCategory,
            weatherDelta = delta,
            live = liveStep,
            alpha = alpha,
            chronic = chronicStep,
            routeLateShare = routeLateShare,
            c = c,
            finalRisk = finalRisk,
        )
    }

    private fun weatherStep(
        slot: List<TripObservation>,
        observations: List<TripObservation>,
        forecast: HourlyWeather?,
        delta: Double,
        margin: Int,
        now: Instant,
    ): StepResult {
        if (forecast == null) return StepResult.skipped(SkipReason.NO_WEATHER_DATA, 0)
        val categories = WeatherImpactCalculator.categories(forecast)
        if (categories.isEmpty()) return StepResult.skipped(SkipReason.NO_BAD_WEATHER_FORECAST, 0)
        val sampleSize = categories.maxOf { WeatherImpactCalculator.sampleSize(it, observations) }
        if (sampleSize < TransferRiskCalculator.MIN_SAMPLES) return StepResult.skipped(SkipReason.TOO_LITTLE_DATA, sampleSize)
        return transferRisk.basicRisk(slot, margin, shift = delta, now = now)
    }

    private val Journey.isCancelled: Boolean get() = cancelled || connectingCancelled
}
