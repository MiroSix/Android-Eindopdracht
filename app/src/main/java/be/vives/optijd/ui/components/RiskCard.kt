package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.R
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.risk.RiskBand
import be.vives.optijd.domain.risk.RiskBreakdown
import be.vives.optijd.domain.risk.SkipReason
import be.vives.optijd.domain.risk.StepDetail
import be.vives.optijd.domain.risk.StepResult
import be.vives.optijd.domain.risk.WeatherCategory
import be.vives.optijd.ui.theme.OpTijdTheme
import java.time.Instant
import kotlin.math.roundToInt

/**
 * The final Transfer Risk of one Departure (spec 04 screen 7): a stat tile with the percentage and
 * the band in words, and a [RiskChip] in the band colour. "?" with an explanation when step 1 had
 * too little data.
 */
@Composable
fun RiskCard(journey: Journey, finalRisk: Double?, modifier: Modifier = Modifier) {
    val cancelled = journey.cancelled || journey.connectingCancelled
    OpTijdCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.risk_title), style = OpTijdTheme.typography.heading)
                Text(
                    text = stringResource(R.string.two_parts, formatTime(journey.scheduledDeparture), journey.vehicleId),
                    style = OpTijdTheme.typography.caption,
                    color = OpTijdTheme.colors.textSecondary,
                )
            }
            RiskChip(finalRisk)
        }
        StatTile(
            label = stringResource(R.string.risk_title),
            value = finalRisk?.let { percentage(it) } ?: stringResource(R.string.risk_unknown),
            hint = when {
                cancelled -> stringResource(R.string.cancelled)
                finalRisk == null -> stringResource(R.string.risk_too_little)
                else -> bandName(RiskBand.of(finalRisk))
            },
            warning = finalRisk == null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** The four steps of the risk engine, one card each: the step's number, sample size and a one-line explanation. */
@Composable
fun RiskSteps(journey: Journey, breakdown: RiskBreakdown, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(OpTijdTheme.dimens.spacingSm)) {
        StepCard(stringResource(R.string.risk_step_basic), breakdown.basic, journey)
        StepCard(stringResource(R.string.risk_step_weather), breakdown.weather, journey)
        StepCard(stringResource(R.string.risk_step_live), breakdown.live, journey)
        StepCard(stringResource(R.string.risk_step_chronic), breakdown.chronic, journey)
    }
}

@Composable
private fun StepCard(title: String, step: StepResult, journey: Journey) {
    val typography = OpTijdTheme.typography
    val colors = OpTijdTheme.colors
    OpTijdCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = title, style = typography.bodyBold, modifier = Modifier.weight(1f))
            Text(
                text = when (step) {
                    is StepResult.Applied -> percentage(step.probability)
                    is StepResult.Skipped -> stringResource(R.string.risk_skipped_value)
                },
                style = typography.heading,
            )
        }
        if (step is StepResult.Applied) {
            Text(
                text = pluralStringResource(R.plurals.trips_count, step.sampleSize, step.sampleSize),
                style = typography.caption,
                color = colors.textSecondary,
            )
        }
        Text(text = explanation(step, journey), style = typography.body, color = colors.text)
    }
}

/** The Dutch one-line explanation of a step, e.g. "Regen voorspeld: historische vertraging +1,8 min". */
@Composable
private fun explanation(step: StepResult, journey: Journey): String = when (step) {
    is StepResult.Skipped -> when (step.reason) {
        SkipReason.TOO_LITTLE_DATA -> stringResource(
            R.string.risk_skipped_too_little,
            pluralStringResource(R.plurals.trips_count, step.sampleSize, step.sampleSize),
        )
        SkipReason.NO_BAD_WEATHER_FORECAST -> stringResource(R.string.risk_skipped_no_bad_weather)
        SkipReason.NO_WEATHER_DATA -> stringResource(R.string.risk_skipped_no_weather)
    }
    is StepResult.Applied -> when (val detail = step.detail) {
        is StepDetail.Basic -> stringResource(R.string.risk_basic_explanation, hourSlotText(journey.scheduledDeparture), detail.margin)
        is StepDetail.Weather -> stringResource(R.string.risk_weather_explanation, weatherName(detail.category), detail.delta)
        is StepDetail.Live -> stringResource(R.string.risk_live_explanation, delayText(detail.liveDelay), percent(detail.alpha))
        is StepDetail.Chronic -> stringResource(
            R.string.risk_chronic_explanation,
            journey.vehicleId,
            percent(detail.pTrain),
            percent(detail.pRoute),
            percent(detail.c),
        )
    }
}

@Composable
private fun weatherName(category: WeatherCategory): String = stringResource(
    when (category) {
        WeatherCategory.RAIN -> R.string.weather_rain
        WeatherCategory.WIND -> R.string.weather_wind
        WeatherCategory.FROST -> R.string.weather_frost
    },
)

@Composable
private fun bandName(band: RiskBand): String = stringResource(
    when (band) {
        RiskBand.LOW -> R.string.risk_band_low
        RiskBand.MEDIUM -> R.string.risk_band_medium
        RiskBand.HIGH -> R.string.risk_band_high
    },
)

private fun percent(share: Double): Int = (share * 100).roundToInt()

@Composable
private fun percentage(share: Double): String = stringResource(R.string.percentage, percent(share))

/** The worked example of spec 03, for the previews. */
internal val previewJourney = Journey(
    vehicleId = "IC1832",
    scheduledDeparture = Instant.parse("2026-12-04T06:42:00Z"),
    departureDelay = 3,
    platform = "5",
    cancelled = false,
    arrivalDelay = 3,
    arrivalAtTransfer = Instant.parse("2026-12-04T07:05:00Z"),
    connectingVehicleId = "IC2034",
    connectingDeparture = Instant.parse("2026-12-04T07:11:00Z"),
    connectingDepartureDelay = 0,
)

internal val previewBreakdown = RiskBreakdown(
    basic = StepResult.Applied(0.231, 24, StepDetail.Basic(margin = 4)),
    weather = StepResult.Applied(0.346, 24, StepDetail.Weather(WeatherCategory.RAIN, 1.8)),
    live = StepResult.Applied(0.455, 9, StepDetail.Live(liveDelay = 3, alpha = 0.5, similarCount = 9)),
    chronic = StepResult.Skipped(SkipReason.TOO_LITTLE_DATA, 3),
    finalRisk = 0.4,
)

@Preview
@Composable
private fun RiskCardPreview() {
    OpTijdTheme {
        Column(
            modifier = Modifier.padding(OpTijdTheme.dimens.spacingLg),
            verticalArrangement = Arrangement.spacedBy(OpTijdTheme.dimens.spacingSm),
        ) {
            RiskCard(previewJourney, previewBreakdown.finalRisk)
            RiskSteps(previewJourney, previewBreakdown)
        }
    }
}
