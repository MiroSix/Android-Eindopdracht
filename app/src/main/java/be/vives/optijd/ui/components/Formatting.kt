package be.vives.optijd.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import be.vives.optijd.R
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

// Shared formatting of times, dates, delays and days for the screens. Times are shown in
// Belgian time (spec 00), whatever the time zone of the phone.

private val BRUSSELS: ZoneId = ZoneId.of("Europe/Brussels")
private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.forLanguageTag("nl-BE"))

/** "07:42" */
fun formatTime(time: LocalTime): String = time.format(TIME_FORMAT)

/** "07:42" in Belgian time. */
fun formatTime(instant: Instant): String = instant.atZone(BRUSSELS).format(TIME_FORMAT)

/** "1 dec 2026" */
fun formatDate(date: LocalDate): String = date.format(DATE_FORMAT)

/** "1 dec 2026" in Belgian time. */
fun formatDate(instant: Instant): String = formatDate(instant.atZone(BRUSSELS).toLocalDate())

/** A delay in minutes: "+3'", "0'" or "-2'". */
@Composable
@ReadOnlyComposable
fun delayText(minutes: Int): String =
    if (minutes > 0) stringResource(R.string.delay_minutes, minutes) else stringResource(R.string.delay_early, minutes)

/** The short Dutch name of a day: "Ma". */
@Composable
@ReadOnlyComposable
fun dayName(day: DayOfWeek): String = stringResource(
    when (day) {
        DayOfWeek.MONDAY -> R.string.day_mon
        DayOfWeek.TUESDAY -> R.string.day_tue
        DayOfWeek.WEDNESDAY -> R.string.day_wed
        DayOfWeek.THURSDAY -> R.string.day_thu
        DayOfWeek.FRIDAY -> R.string.day_fri
        DayOfWeek.SATURDAY -> R.string.day_sat
        DayOfWeek.SUNDAY -> R.string.day_sun
    },
)

/** The hour slot of a Departure in Belgian time, as used by the risk engine: "07:00–07:59". */
@Composable
@ReadOnlyComposable
fun hourSlotText(instant: Instant): String {
    val hour = instant.atZone(BRUSSELS).hour
    return stringResource(R.string.time_range, formatTime(LocalTime.of(hour, 0)), formatTime(LocalTime.of(hour, 59)))
}
