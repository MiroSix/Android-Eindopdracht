package be.vives.optijd.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A user's saved Route. The three station columns point to [StationEntity]; RESTRICT makes it
 * impossible to delete a Station that a Route still uses.
 */
@Entity(
    tableName = "routes",
    foreignKeys = [
        ForeignKey(
            entity = StationEntity::class,
            parentColumns = ["id"],
            childColumns = ["fromStationId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = StationEntity::class,
            parentColumns = ["id"],
            childColumns = ["toStationId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = StationEntity::class,
            parentColumns = ["id"],
            childColumns = ["transferStationId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index("userId"),
        Index("fromStationId"),
        Index("toStationId"),
        Index("transferStationId"),
    ],
)
data class RouteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Firebase uid of the owner: every Route query filters on it. */
    val userId: String,
    val fromStationId: String,
    val toStationId: String,
    /** Null for a Direct Route. */
    val transferStationId: String?,
    val label: String,
    /** Bitmask of travel days: bit 0 = Monday … bit 6 = Sunday. */
    val travelDays: Int,
    /** Start of the Departure Window in minutes since midnight (0–1439). */
    val windowStartMinute: Int,
    /** End of the Departure Window in minutes since midnight. */
    val windowEndMinute: Int,
    /** Epoch day of the last day the background worker logged; null = never. */
    val lastLoggedDate: Long? = null,
)
