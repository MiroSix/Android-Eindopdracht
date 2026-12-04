package be.vives.optijd.domain.model

import kotlinx.serialization.Serializable

/**
 * A Belgian railway station, identified by its iRail id.
 *
 * @Serializable (plain Kotlin, no Android) so an editor can keep a chosen Station in its
 * SavedStateHandle across process death.
 */
@Serializable
data class Station(
    val id: String,
    val name: String,
    val lat: Double,
    val lon: Double,
)
