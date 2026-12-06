package be.vives.optijd.domain.model

/** A Belgian railway station, identified by its iRail id. */
data class Station(
    val id: String,
    val name: String,
    val lat: Double,
    val lon: Double,
)
