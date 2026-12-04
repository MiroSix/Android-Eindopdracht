package be.vives.optijd.domain.risk

import be.vives.optijd.domain.risk.RiskTestData.now
import be.vives.optijd.domain.risk.RiskTestData.obs
import org.junit.Assert.assertEquals
import org.junit.Test

class LiveDelayEstimatorTest {

    private val estimator = LiveDelayEstimator(TransferRiskCalculator(halfLifeDays = Double.POSITIVE_INFINITY))

    @Test
    fun alpha_fallsFrom08AtDepartureTo02AfterAnHour() {
        assertEquals(0.8, estimator.alpha(0.0), 1e-9)
        assertEquals(0.5, estimator.alpha(30.0), 1e-9)
        assertEquals(0.2, estimator.alpha(60.0), 1e-9)
        assertEquals(0.2, estimator.alpha(90.0), 1e-9)
    }

    @Test
    fun similarObservations_areWithinOneMinuteOfLiveDelay() {
        // Live delay 3: departure delays 2, 3 and 4 are similar; 1 and 5 are not.
        val similarMissed = listOf(2, 3, 4).map { obs(departureDelay = it, d1 = 9) }
        val similarHit = listOf(2, 4).map { obs(departureDelay = it, d1 = 0) }
        val notSimilar = listOf(1, 5).map { obs(departureDelay = it, d1 = 9) }

        val result = estimator.estimate(
            liveDelay = 3, minutesUntilDeparture = 30.0,
            routeObservations = similarMissed + similarHit + notSimilar, margin = 4, now = now,
        ) as StepResult.Applied

        assertEquals((3.0 + 1) / (5 + 2), result.probability, 1e-9)
        assertEquals(5, result.sampleSize)
        assertEquals(StepDetail.Live(liveDelay = 3, alpha = 0.5, similarCount = 5), result.detail)
    }

    @Test
    fun fewerThanFiveSimilar_isSkipped() {
        val observations = List(4) { obs(departureDelay = 3) } + List(10) { obs(departureDelay = 10) }

        val result = estimator.estimate(3, 30.0, observations, margin = 4, now = now)

        assertEquals(StepResult.Skipped(SkipReason.TOO_LITTLE_DATA, 4), result)
    }
}
