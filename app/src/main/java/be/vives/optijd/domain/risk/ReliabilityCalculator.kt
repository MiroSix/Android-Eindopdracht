package be.vives.optijd.domain.risk

import be.vives.optijd.domain.model.TripObservation
import kotlin.math.ceil

/**
 * How punctual a Route has been (spec 03). Delays are `d1` (arrival delay) in minutes.
 * [averageDelay] and [p90Delay] are null when every observation was cancelled.
 */
data class Reliability(
    val onTimeShare: Double,
    val averageDelay: Double?,
    val p90Delay: Int?,
    val cancelledShare: Double,
    val sampleSize: Int,
)

/** Computes the [Reliability] of a Route from all its Trip Observations, unweighted (spec 03). */
class ReliabilityCalculator {

    /** Null when there are fewer than [MIN_SAMPLES] observations. */
    fun calculate(observations: List<TripObservation>): Reliability? {
        if (observations.size < MIN_SAMPLES) return null
        val n = observations.size.toDouble()

        // A cancelled train has no meaningful delay, so it only counts in onTime and cancelled shares.
        val delays = observations.filterNot { it.cancelled }.map { it.arrivalDelay }.sorted()
        val onTime = observations.count { !it.cancelled && it.arrivalDelay < LATE_THRESHOLD }

        return Reliability(
            onTimeShare = onTime / n,
            averageDelay = if (delays.isEmpty()) null else delays.average(),
            // Nearest-rank percentile: the value at index ceil(0.9 · n) − 1 of the sorted list.
            p90Delay = if (delays.isEmpty()) null else delays[ceil(0.9 * delays.size).toInt() - 1],
            cancelledShare = observations.count { it.cancelled } / n,
            sampleSize = observations.size,
        )
    }

    private companion object {
        const val MIN_SAMPLES = 5

        /** A delay of this many minutes or more counts as late. */
        const val LATE_THRESHOLD = 6
    }
}
