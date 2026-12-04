package be.vives.optijd.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One recorded Trip Observation of a Route. Deleting the Route deletes its observations (CASCADE).
 * The unique index on (routeId, vehicleId, scheduledDeparture) makes the worker's upserts
 * idempotent: logging the same Journey twice keeps one row.
 */
@Entity(
    tableName = "trip_observations",
    foreignKeys = [
        ForeignKey(
            entity = RouteEntity::class,
            parentColumns = ["id"],
            childColumns = ["routeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("routeId"),
        Index(value = ["routeId", "vehicleId", "scheduledDeparture"], unique = true),
    ],
)
data class TripObservationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routeId: Long,
    /** Train short name, e.g. `IC1832`. */
    val vehicleId: String,
    /** Epoch millis, first train at the departure station. */
    val scheduledDeparture: Long,
    /** Minutes, first train at the departure station. */
    val departureDelay: Int,
    /** Minutes, first train at the transfer station (or destination for a Direct Route): `d1`. */
    val arrivalDelay: Int,
    /** Minutes, second train at the transfer station: `d2`. Null for a Direct Route. */
    val connectingDepartureDelay: Int?,
    /** Scheduled minutes between arrival and connecting departure: `S`. Null for a Direct Route. */
    val transferTime: Int?,
    val missedTransfer: Boolean,
    val cancelled: Boolean,
    val platform: String?,
    /** °C at the departure hour. */
    val temperature: Double?,
    /** mm/h at the departure hour. */
    val precipitation: Double?,
    /** km/h at the departure hour. */
    val windGusts: Double?,
    /** Epoch millis when saved. */
    val recordedAt: Long,
    val isManual: Boolean,
)
