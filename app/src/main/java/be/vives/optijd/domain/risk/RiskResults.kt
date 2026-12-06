package be.vives.optijd.domain.risk

import be.vives.optijd.domain.model.Journey

/**
 * The outcome of one step of the risk engine (spec 03). [probability] is the step's own number
 * (0.0–1.0), or null when the step was skipped; [skipReason] then says why. [sampleSize] is how
 * many observations the step used, or had when skipped, so the UI can say "te weinig gegevens (3 ritten)".
 */
data class StepResult(
    val probability: Double?,
    val sampleSize: Int,
    val skipReason: SkipReason? = null,
) {
    companion object {
        fun skipped(reason: SkipReason, sampleSize: Int) = StepResult(null, sampleSize, reason)
    }
}

/** Why a step of the risk engine was skipped. */
enum class SkipReason { TOO_LITTLE_DATA, NO_BAD_WEATHER_FORECAST, NO_WEATHER_DATA }

/**
 * All four steps for one Journey, the numbers the risk breakdown dialog on Route Detail explains them with, and the
 * combined Transfer Risk ([finalRisk] null when step 1 was skipped).
 */
data class RiskBreakdown(
    val basic: StepResult,
    /** Step 1: the margin S − m in minutes a Transfer is judged against. */
    val margin: Int,
    val weather: StepResult,
    /** Step 2: the worst kind of bad weather forecast (null if none) and the extra delay Δ it caused before. */
    val weatherCategory: WeatherCategory?,
    val weatherDelta: Double,
    val live: StepResult,
    /** Step 3: how much the live delay counts (0.2–0.8; 0 when the step was skipped). */
    val alpha: Double,
    /** Step 4: its probability is the Train's late share; [routeLateShare] is the Route's, [c] the extra factor. */
    val chronic: StepResult,
    val routeLateShare: Double,
    val c: Double,
    val finalRisk: Double?,
)

/** The Transfer Risk of one Journey; [breakdown] is null for a Direct Route (no Transfer, no risk). */
data class DepartureRisk(val journey: Journey, val breakdown: RiskBreakdown?)
