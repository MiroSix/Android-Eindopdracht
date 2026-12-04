package be.vives.optijd.domain.risk

import org.junit.Assert.assertEquals
import org.junit.Test

/** Band boundaries from spec 03: Low < 20%, Medium 20–50%, High > 50%. */
class RiskBandTest {

    @Test
    fun riskBelowTwentyPercentIsLow() {
        assertEquals(RiskBand.LOW, RiskBand.of(0.0))
        assertEquals(RiskBand.LOW, RiskBand.of(0.199))
    }

    @Test
    fun riskFromTwentyUpToFiftyPercentIsMedium() {
        assertEquals(RiskBand.MEDIUM, RiskBand.of(0.2))
        assertEquals(RiskBand.MEDIUM, RiskBand.of(0.35))
        assertEquals(RiskBand.MEDIUM, RiskBand.of(0.5))
    }

    @Test
    fun riskAboveFiftyPercentIsHigh() {
        assertEquals(RiskBand.HIGH, RiskBand.of(0.501))
        assertEquals(RiskBand.HIGH, RiskBand.of(1.0))
    }
}
