package be.vives.optijd.domain.risk

import be.vives.optijd.domain.risk.RiskTestData.now
import be.vives.optijd.domain.risk.RiskTestData.obs
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class ChronicLatenessCalculatorTest {

    private val calculator = ChronicLatenessCalculator()

    /** Observation of [vehicleId] [daysAgo] days before now; late when [late]. */
    private fun trip(vehicleId: String, late: Boolean, daysAgo: Long) =
        obs(vehicleId = vehicleId, d1 = if (late) 6 else 5, scheduledDeparture = now - Duration.ofDays(daysAgo))

    @Test
    fun onlyLastTwentyTripsOfTheTrainCount() {
        // IC1832: the 20 newest trips are 10 late (50%); 10 older trips are all late and ignored.
        // Other trains: 30 on time. Route: 20 late of 60 → 1/3. c = (0.5 − 1/3) / (1/3) = 0.5.
        val newest = (1L..20L).map { trip("IC1832", late = it % 2 == 0L, daysAgo = it) }
        val older = (21L..30L).map { trip("IC1832", late = true, daysAgo = it) }
        val others = (1L..30L).map { trip("IC2034", late = false, daysAgo = it) }

        val result = calculator.calculate("IC1832", newest + older + others) as StepResult.Applied

        assertEquals(StepDetail.Chronic(c = 0.5, pTrain = 0.5, pRoute = 20.0 / 60), result.detail)
        assertEquals(0.5, result.probability, 1e-9)
        assertEquals(20, result.sampleSize)
    }

    @Test
    fun c_isClampedBetweenZeroAndHalf() {
        // Train late 1 of 5 (20%), route 6 of 10 (60%) → negative → 0.
        val punctual = (1L..5L).map { trip("IC1832", late = it == 1L, daysAgo = it) } +
            (1L..5L).map { trip("IC2034", late = true, daysAgo = it) }
        // Train late 5 of 5, route 5 of 10 → (1 − 0.5) / 0.5 = 1 → 0.5.
        val chronic = (1L..5L).map { trip("IC1832", late = true, daysAgo = it) } +
            (1L..5L).map { trip("IC2034", late = false, daysAgo = it) }

        assertEquals(0.0, c(calculator.calculate("IC1832", punctual)), 1e-9)
        assertEquals(0.5, c(calculator.calculate("IC1832", chronic)), 1e-9)
    }

    @Test
    fun routeNeverLate_givesZero() {
        val observations = (1L..5L).map { trip("IC1832", late = false, daysAgo = it) }

        assertEquals(0.0, c(calculator.calculate("IC1832", observations)), 1e-9)
    }

    @Test
    fun cancelledCountsAsLate() {
        val observations = List(5) { obs(vehicleId = "IC1832", d1 = 0, cancelled = true) } +
            List(5) { obs(vehicleId = "IC2034", d1 = 0) }

        val detail = (calculator.calculate("IC1832", observations) as StepResult.Applied).detail as StepDetail.Chronic

        assertEquals(1.0, detail.pTrain, 1e-9)
        assertEquals(0.5, detail.pRoute, 1e-9)
    }

    @Test
    fun fewerThanFiveTripsOfTheTrain_isSkipped() {
        val observations = (1L..4L).map { trip("IC1832", late = true, daysAgo = it) } +
            (1L..10L).map { trip("IC2034", late = false, daysAgo = it) }

        assertEquals(StepResult.Skipped(SkipReason.TOO_LITTLE_DATA, 4), calculator.calculate("IC1832", observations))
    }

    private fun c(result: StepResult) = ((result as StepResult.Applied).detail as StepDetail.Chronic).c
}
