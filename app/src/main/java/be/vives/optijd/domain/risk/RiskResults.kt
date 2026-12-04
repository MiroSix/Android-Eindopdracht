package be.vives.optijd.domain.risk

import be.vives.optijd.domain.model.Journey

/** The outcome of one step of the risk engine (spec 03): applied with a probability, or skipped with a reason. */
sealed interface StepResult {
    /** [probability] is the step's own number (0.0–1.0); [detail] holds the extra numbers Insights shows. */
    data class Applied(val probability: Double, val sampleSize: Int, val detail: StepDetail) : StepResult

    /** [sampleSize] is how many observations there were, so the UI can say "te weinig gegevens (3 ritten)". */
    data class Skipped(val reason: SkipReason, val sampleSize: Int) : StepResult
}

/** Why a step of the risk engine was skipped. */
enum class SkipReason { TOO_LITTLE_DATA, NO_BAD_WEATHER_FORECAST, NO_WEATHER_DATA }

/** The step-specific numbers of an applied step, shown on the Insights screen. */
sealed interface StepDetail {
    /** Step 1: Missed Transfers in the hour slot, judged against [margin] minutes. */
    data class Basic(val margin: Int) : StepDetail

    /** Step 2: bad weather [category] is forecast; history adds [delta] minutes to the first train. */
    data class Weather(val category: WeatherCategory, val delta: Double) : StepDetail

    /** Step 3: the live delay [liveDelay] weighs [alpha] (0.2–0.8); [similarCount] past trips had a similar delay. */
    data class Live(val liveDelay: Int, val alpha: Double, val similarCount: Int) : StepDetail

    /** Step 4: this Train is late in [pTrain] of its trips against [pRoute] for the Route, which adds factor [c]. */
    data class Chronic(val c: Double, val pTrain: Double, val pRoute: Double) : StepDetail
}

/** All four steps for one Journey, plus the combined Transfer Risk ([finalRisk] null when step 1 was skipped). */
data class RiskBreakdown(
    val basic: StepResult,
    val weather: StepResult,
    val live: StepResult,
    val chronic: StepResult,
    val finalRisk: Double?,
)

/** The Transfer Risk of one Journey; [breakdown] is null for a Direct Route (no Transfer, no risk). */
data class DepartureRisk(val journey: Journey, val breakdown: RiskBreakdown?)
