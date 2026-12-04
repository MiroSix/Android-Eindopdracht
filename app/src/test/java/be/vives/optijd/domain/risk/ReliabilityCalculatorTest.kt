package be.vives.optijd.domain.risk

import be.vives.optijd.domain.model.TripObservation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class ReliabilityCalculatorTest {

    private val calculator = ReliabilityCalculator()

    @Test
    fun fewerThanFiveObservations_returnsNull() {
        val observations = listOf(0, 1, 2, 3).map { observation(arrivalDelay = it) }

        assertNull(calculator.calculate(observations))
    }

    @Test
    fun computesOnTimeShareAverageAndP90() {
        // d1 = 0..9: on time (< 6) = 0..5 → 6 of 10; mean 4.5; P90 nearest-rank: ceil(9) − 1 = index 8 → 8.
        val observations = (0..9).map { observation(arrivalDelay = it) }

        val reliability = calculator.calculate(observations)!!

        assertEquals(0.6, reliability.onTimeShare, 1e-9)
        assertEquals(4.5, reliability.averageDelay!!, 1e-9)
        assertEquals(8, reliability.p90Delay)
        assertEquals(0.0, reliability.cancelledShare, 1e-9)
        assertEquals(10, reliability.sampleSize)
    }

    @Test
    fun cancelledObservations_areExcludedFromDelayStats_andNeverOnTime() {
        val observations = listOf(
            observation(arrivalDelay = 2),
            observation(arrivalDelay = 4),
            observation(arrivalDelay = 6),
            observation(arrivalDelay = 0, cancelled = true),
            observation(arrivalDelay = 0, cancelled = true),
        )

        val reliability = calculator.calculate(observations)!!

        assertEquals(0.4, reliability.onTimeShare, 1e-9) // 2 and 4 of 5
        assertEquals(4.0, reliability.averageDelay!!, 1e-9) // (2 + 4 + 6) / 3
        assertEquals(6, reliability.p90Delay) // ceil(2.7) − 1 = index 2
        assertEquals(0.4, reliability.cancelledShare, 1e-9)
        assertEquals(5, reliability.sampleSize)
    }

    @Test
    fun allCancelled_hasNoDelayStats() {
        val observations = List(5) { observation(arrivalDelay = 0, cancelled = true) }

        val reliability = calculator.calculate(observations)!!

        assertNull(reliability.averageDelay)
        assertNull(reliability.p90Delay)
        assertEquals(1.0, reliability.cancelledShare, 1e-9)
    }

    private fun observation(arrivalDelay: Int, cancelled: Boolean = false) = TripObservation(
        routeId = 1,
        vehicleId = "IC1832",
        scheduledDeparture = Instant.EPOCH,
        departureDelay = 0,
        arrivalDelay = arrivalDelay,
        connectingDepartureDelay = null,
        transferTime = null,
        missedTransfer = false,
        cancelled = cancelled,
        platform = null,
        temperature = null,
        precipitation = null,
        windGusts = null,
        recordedAt = Instant.EPOCH,
        isManual = false,
    )
}
