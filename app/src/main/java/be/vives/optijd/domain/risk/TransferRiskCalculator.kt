package be.vives.optijd.domain.risk

import be.vives.optijd.domain.model.TripObservation
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.math.pow

/**
 * Step 1 of the risk engine (spec 03): the share of Missed Transfers in the hour slot of a
 * Departure, smoothed and weighted by recency. Also offers the weighted miss probability that
 * step 3 reuses.
 *
 * @param halfLifeDays after this many days an observation counts half as much; tests pass
 * `Double.POSITIVE_INFINITY` so every observation weighs 1.
 */
class TransferRiskCalculator(private val halfLifeDays: Double = HALF_LIFE_DAYS) {

    /** The observations whose departure (Brussels time) is in the same clock hour as [departure], on any day. */
    fun slotObservations(observations: List<TripObservation>, departure: Instant): List<TripObservation> {
        val hour = departure.atZone(BRUSSELS).hour
        return observations.filter { it.scheduledDeparture.atZone(BRUSSELS).hour == hour }
    }

    /** Smoothed weighted probability of a Missed Transfer over [slotObservations], or skipped with < 5. */
    fun basicRisk(slotObservations: List<TripObservation>, margin: Int, shift: Double = 0.0, now: Instant): StepResult {
        val usable = usableObservations(slotObservations)
        if (usable.size < MIN_SAMPLES) return StepResult.Skipped(SkipReason.TOO_LITTLE_DATA, usable.size)
        return StepResult.Applied(missProbability(usable, margin, shift, now), usable.size, StepDetail.Basic(margin))
    }

    /** `P = (Σ w·missed + 1) / (Σ w + 2)`: the +1 / +2 keep few observations from giving 0% or 100%. */
    fun missProbability(observations: List<TripObservation>, margin: Int, shift: Double, now: Instant): Double {
        var weightedMissed = 0.0
        var totalWeight = 0.0
        for (observation in observations) {
            val weight = weight(observation, now)
            totalWeight += weight
            if (isMissed(observation, margin, shift)) weightedMissed += weight
        }
        return (weightedMissed + 1) / (totalWeight + 2)
    }

    private fun weight(observation: TripObservation, now: Instant): Double {
        // A (mistyped) future date would get a weight above 1; it counts as brand new instead.
        val ageDays = (Duration.between(observation.scheduledDeparture, now).toMillis() / MILLIS_PER_DAY).coerceAtLeast(0.0)
        return 0.5.pow(ageDays / halfLifeDays)
    }

    private fun isMissed(observation: TripObservation, margin: Int, shift: Double): Boolean {
        val d2 = observation.connectingDepartureDelay ?: return observation.cancelled
        return observation.cancelled || observation.arrivalDelay + shift - d2 > margin
    }

    companion object {
        const val HALF_LIFE_DAYS = 30.0
        const val MIN_SAMPLES = 5
        private const val MILLIS_PER_DAY = 24.0 * 60 * 60 * 1000
        private val BRUSSELS: ZoneId = ZoneId.of("Europe/Brussels")

        /**
         * Observations without `d2` say nothing about the Transfer and are ignored, except a
         * cancelled one: a cancelled train is a Missed Transfer whatever the delays were.
         */
        fun usableObservations(observations: List<TripObservation>): List<TripObservation> =
            observations.filter { it.connectingDepartureDelay != null || it.cancelled }
    }
}
