package be.vives.optijd.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * A user's saved, recurring travel pair with an optional transfer Station and a Departure Window
 * (windowStart–windowEnd) on its travel days.
 */
data class Route(
    /** 0 for a Route that has not been saved yet. */
    val id: Long = 0,
    val label: String,
    val from: Station,
    val to: Station,
    /** Null for a Direct Route. */
    val transfer: Station?,
    val travelDays: Set<DayOfWeek>,
    val windowStart: LocalTime,
    val windowEnd: LocalTime,
    /** Last day the background worker logged this Route; null = never (spec 06). */
    val lastLoggedDate: LocalDate? = null,
) {
    val isDirect: Boolean get() = transfer == null
}
