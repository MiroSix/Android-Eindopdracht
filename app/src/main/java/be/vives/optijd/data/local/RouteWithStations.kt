package be.vives.optijd.data.local

import androidx.room.Embedded
import androidx.room.Relation

/** A [RouteEntity] together with its departure, destination and optional transfer Station. */
data class RouteWithStations(
    @Embedded val route: RouteEntity,
    @Relation(parentColumn = "fromStationId", entityColumn = "id")
    val from: StationEntity,
    @Relation(parentColumn = "toStationId", entityColumn = "id")
    val to: StationEntity,
    @Relation(parentColumn = "transferStationId", entityColumn = "id")
    val transfer: StationEntity?,
)
