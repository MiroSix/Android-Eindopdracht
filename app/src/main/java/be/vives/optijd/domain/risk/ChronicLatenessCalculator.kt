package be.vives.optijd.domain.risk

import be.vives.optijd.domain.model.TripObservation

/**
 * Step 4 of the risk engine (spec 03): is this Train late more often than the Route as a whole?
 * If so, the risk is raised by factor `1 + c`, with c at most 0.5.
 */
class ChronicLatenessCalculator {

    /**
     * Compares the late share of the last 20 trips of [vehicleId] (`pTrain`) with that of all
     * [routeObservations] (`pRoute`, unweighted). Skipped when the Train has fewer than 5 trips.
     * The applied probability is `pTrain`; the detail carries c.
     */
    fun calculate(vehicleId: String, routeObservations: List<TripObservation>): StepResult {
        val trainHistory = routeObservations
            .filter { it.vehicleId == vehicleId }
            .sortedByDescending { it.scheduledDeparture }
            .take(TRAIN_HISTORY_SIZE)
        if (trainHistory.size < MIN_SAMPLES) return StepResult.Skipped(SkipReason.TOO_LITTLE_DATA, trainHistory.size)

        val pTrain = lateShare(trainHistory)
        val pRoute = lateShare(routeObservations)
        // pRoute = 0 would divide by zero: then any lateness of the Train is fully "chronic".
        val c = if (pRoute == 0.0) {
            if (pTrain > 0) MAX_C else 0.0
        } else {
            ((pTrain - pRoute) / pRoute).coerceIn(0.0, MAX_C)
        }
        return StepResult.Applied(pTrain, trainHistory.size, StepDetail.Chronic(c, pTrain, pRoute))
    }

    private fun lateShare(observations: List<TripObservation>): Double =
        observations.count { it.cancelled || it.arrivalDelay >= LATE_THRESHOLD }.toDouble() / observations.size

    private companion object {
        const val MIN_SAMPLES = 5
        const val TRAIN_HISTORY_SIZE = 20
        const val LATE_THRESHOLD = 6
        const val MAX_C = 0.5
    }
}
