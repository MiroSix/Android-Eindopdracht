package be.vives.optijd.domain.risk

import be.vives.optijd.domain.risk.RiskTestData.now
import be.vives.optijd.domain.risk.RiskTestData.obs
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class ChronicLatenessCalculatorTest {

    private val calculator = ChronicLatenessCalculator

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
        val all = newest + older + others

        val result = calculator.calculate("IC1832", all)

        assertEquals(StepResult(probability = 0.5, sampleSize = 20), result)
        assertEquals(20.0 / 60, calculator.lateShare(all), 1e-9)
        assertEquals(0.5, calculator.c(pTrain = 0.5, pRoute = 20.0 / 60), 1e-9)
    }

    @Test
    fun c_isClampedBetweenZeroAndHalf() {
        // Train late 20%, route 60% → negative → 0. Train late 100%, route 50% → 1 → 0.5.
        assertEquals(0.0, calculator.c(pTrain = 0.2, pRoute = 0.6), 1e-9)
        assertEquals(0.5, calculator.c(pTrain = 1.0, pRoute = 0.5), 1e-9)
    }

    @Test
    fun routeNeverLate_givesZero() {
        assertEquals(0.0, calculator.c(pTrain = 0.0, pRoute = 0.0), 1e-9)
    }

    @Test
    fun cancelledCountsAsLate() {
        val observations = List(5) { obs(vehicleId = "IC1832", d1 = 0, cancelled = true) } +
            List(5) { obs(vehicleId = "IC2034", d1 = 0) }

        assertEquals(1.0, calculator.calculate("IC1832", observations).probability!!, 1e-9)
        assertEquals(0.5, calculator.lateShare(observations), 1e-9)
    }

    @Test
    fun fewerThanFiveTripsOfTheTrain_isSkipped() {
        val observations = (1L..4L).map { trip("IC1832", late = true, daysAgo = it) } +
            (1L..10L).map { trip("IC2034", late = false, daysAgo = it) }

        assertEquals(StepResult.skipped(SkipReason.TOO_LITTLE_DATA, 4), calculator.calculate("IC1832", observations))
    }
}
