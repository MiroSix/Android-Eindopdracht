package be.vives.optijd.domain.risk

/**
 * The band a Transfer Risk falls into, used by the UI to pick the risk colour (spec 03 / 08).
 * The UI shows the percentage too, so the colour is never the only signal.
 */
enum class RiskBand {
    LOW,
    MEDIUM,
    HIGH;

    companion object {
        /** Maps a risk between 0.0 and 1.0 to its band. */
        fun of(risk: Double): RiskBand = when {
            risk < 0.2 -> LOW
            risk <= 0.5 -> MEDIUM
            else -> HIGH
        }
    }
}
