package be.vives.optijd.domain.risk

import be.vives.optijd.domain.model.TripObservation
import java.time.Instant
import kotlin.math.abs

/**
 * Step 3 of the risk engine (spec 03): what history says about trips that left with about the
 * same delay as the train has now (`P_live`), and how much that should count (α).
 */
class LiveDelayEstimator(private val transferRisk: TransferRiskCalculator) {

    /**
     * Weight of the live delay: 0.8 at departure, falling to 0.2 an hour before. Far ahead the
     * current delay says little, because a lot can still change.
     */
    fun alpha(minutesUntilDeparture: Double): Double =
        0.8 - 0.6 * (minutesUntilDeparture / 60).coerceIn(0.0, 1.0)

    /**
     * `P_live` over the observations whose departure delay is within 1 minute of [liveDelay]
     * (no weather shift), or skipped with fewer than 5 of them. The detail carries α.
     */
    fun estimate(
        liveDelay: Int,
        minutesUntilDeparture: Double,
        routeObservations: List<TripObservation>,
        margin: Int,
        now: Instant,
    ): StepResult {
        val similar = TransferRiskCalculator.usableObservations(routeObservations)
            .filter { abs(it.departureDelay - liveDelay) <= 1 }
        if (similar.size < TransferRiskCalculator.MIN_SAMPLES) {
            return StepResult.Skipped(SkipReason.TOO_LITTLE_DATA, similar.size)
        }
        return StepResult.Applied(
            probability = transferRisk.missProbability(similar, margin, shift = 0.0, now = now),
            sampleSize = similar.size,
            detail = StepDetail.Live(liveDelay, alpha(minutesUntilDeparture), similar.size),
        )
    }
}
