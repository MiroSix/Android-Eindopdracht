package be.vives.optijd.domain.risk

import be.vives.optijd.domain.model.TripObservation

/**
 * Step 4 of the risk engine (spec 03): is this Train late more often than the Route as a whole?
 * If so, the risk is raised by factor `1 + c`, with c at most 0.5.
 */
object ChronicLatenessCalculator {

    private const val MIN_SAMPLES = 5
    private const val TRAIN_HISTORY_SIZE = 20
    private const val LATE_THRESHOLD = 6
    private const val MAX_C = 0.5

    /**
     * The late share of the last 20 trips of [vehicleId] (`pTrain`) as the step's probability.
     * Skipped when the Train has fewer than 5 trips.
     */
    fun calculate(vehicleId: String, routeObservations: List<TripObservation>): StepResult {
        val trainHistory = routeObservations
            .filter { it.vehicleId == vehicleId }
            .sortedByDescending { it.scheduledDeparture }
            .take(TRAIN_HISTORY_SIZE)
        if (trainHistory.size < MIN_SAMPLES) return StepResult.skipped(SkipReason.TOO_LITTLE_DATA, trainHistory.size)
        return StepResult(lateShare(trainHistory), trainHistory.size)
    }

    /** `c = (pTrain − pRoute) / pRoute`, kept between 0 and 0.5. */
    fun c(pTrain: Double, pRoute: Double): Double {
        // pRoute = 0 would divide by zero: then any lateness of the Train is fully "chronic".
        if (pRoute == 0.0) return if (pTrain > 0) MAX_C else 0.0
        return ((pTrain - pRoute) / pRoute).coerceIn(0.0, MAX_C)
    }

    /** Share of [observations] that arrived 6+ minutes late or were cancelled (unweighted); 0 when empty. */
    fun lateShare(observations: List<TripObservation>): Double {
        if (observations.isEmpty()) return 0.0
        return observations.count { it.cancelled || it.arrivalDelay >= LATE_THRESHOLD }.toDouble() / observations.size
    }
}
