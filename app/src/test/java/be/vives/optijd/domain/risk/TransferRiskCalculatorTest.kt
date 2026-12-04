package be.vives.optijd.domain.risk

import be.vives.optijd.domain.risk.RiskTestData.brussels
import be.vives.optijd.domain.risk.RiskTestData.now
import be.vives.optijd.domain.risk.RiskTestData.obs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

class TransferRiskCalculatorTest {

    private val calculator = TransferRiskCalculator(halfLifeDays = Double.POSITIVE_INFINITY)

    @Test
    fun smoothedProbability_overMissedObservations() {
        // margin 4: d1 − d2 = 5 is missed (2 of them), 4 is not (4 of them) → (2 + 1) / (6 + 2).
        val observations = List(2) { obs(d1 = 5) } + List(4) { obs(d1 = 4) }

        val result = calculator.basicRisk(observations, margin = 4, now = now) as StepResult.Applied

        assertEquals(3.0 / 8, result.probability, 1e-9)
        assertEquals(6, result.sampleSize)
    }

    @Test
    fun recencyWeights_oldObservationWeighsLess() {
        // Half-life 30 days: a miss of today weighs 1, a miss 30 days old weighs 0.5.
        val weighted = TransferRiskCalculator(halfLifeDays = 30.0)
        val recentMisses = List(5) { obs(d1 = 9, scheduledDeparture = now) }
        val oldMisses = List(5) { obs(d1 = 9, scheduledDeparture = now - Duration.ofDays(30)) }
        val hits = List(5) { obs(d1 = 0, scheduledDeparture = now) }

        val withRecentMisses = weighted.basicRisk(recentMisses + hits, margin = 4, now = now) as StepResult.Applied
        val withOldMisses = weighted.basicRisk(oldMisses + hits, margin = 4, now = now) as StepResult.Applied

        assertEquals((5.0 + 1) / (10 + 2), withRecentMisses.probability, 1e-9)
        assertEquals((2.5 + 1) / (7.5 + 2), withOldMisses.probability, 1e-9)
    }

    @Test
    fun futureObservation_weighsNoMoreThanANewOne() {
        val weighted = TransferRiskCalculator(halfLifeDays = 30.0)
        val futureMisses = List(5) { obs(d1 = 9, scheduledDeparture = now + Duration.ofDays(30)) }
        val hits = List(5) { obs(d1 = 0, scheduledDeparture = now) }

        val result = weighted.basicRisk(futureMisses + hits, margin = 4, now = now) as StepResult.Applied

        assertEquals((5.0 + 1) / (10 + 2), result.probability, 1e-9)
    }

    @Test
    fun hourSlot_keepsSameClockHourOnAnyDay() {
        val inSlot = listOf(
            obs(scheduledDeparture = brussels("2026-11-02T07:00")),
            obs(scheduledDeparture = brussels("2026-11-20T07:59")),
            // Summer time: 07:42 in Brussels is 05:42 UTC, still the 07:00 slot.
            obs(scheduledDeparture = brussels("2026-07-01T07:42")),
        )
        val outside = listOf(
            obs(scheduledDeparture = brussels("2026-11-02T06:59")),
            obs(scheduledDeparture = brussels("2026-11-02T08:00")),
        )

        val slot = calculator.slotObservations(inSlot + outside, departure = brussels("2026-12-04T07:42"))

        assertEquals(inSlot, slot)
    }

    @Test
    fun cancelledObservation_countsAsMissed() {
        // Delays alone would not miss (d1 − d2 = 0), but a cancelled train always does.
        val observations = List(5) { obs(d1 = 0, cancelled = true) }

        val result = calculator.basicRisk(observations, margin = 4, now = now) as StepResult.Applied

        assertEquals(6.0 / 7, result.probability, 1e-9)
    }

    @Test
    fun weatherShift_isAddedToFirstTrainDelay() {
        // d1 − d2 = 3 is within margin 4, but with a shift of 1.8 it becomes 4.8 > 4.
        val observations = List(5) { obs(d1 = 3) }

        val withoutShift = calculator.basicRisk(observations, margin = 4, now = now) as StepResult.Applied
        val withShift = calculator.basicRisk(observations, margin = 4, shift = 1.8, now = now) as StepResult.Applied

        assertEquals(1.0 / 7, withoutShift.probability, 1e-9)
        assertEquals(6.0 / 7, withShift.probability, 1e-9)
    }

    @Test
    fun fewerThanFiveObservations_isSkipped() {
        // The observation without d2 is not usable, so only 4 count.
        val observations = List(4) { obs() } + obs(d2 = null)

        val result = calculator.basicRisk(observations, margin = 4, now = now)

        assertEquals(StepResult.Skipped(SkipReason.TOO_LITTLE_DATA, 4), result)
    }

    @Test
    fun cancelledWithoutConnectingDelay_isStillUsed() {
        val observations = List(4) { obs() } + obs(d2 = null, cancelled = true)

        assertTrue(calculator.basicRisk(observations, margin = 4, now = now) is StepResult.Applied)
    }
}
