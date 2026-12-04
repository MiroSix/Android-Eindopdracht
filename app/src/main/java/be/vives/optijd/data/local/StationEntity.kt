package be.vives.optijd.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A Belgian railway station as cached from iRail `/stations`.
 * Shared by all users, so it has no userId.
 */
@Entity(tableName = "stations")
data class StationEntity(
    /** iRail id, e.g. `BE.NMBS.008891009`. */
    @PrimaryKey val id: String,
    /** Dutch name (`lang=nl`). */
    val name: String,
    /** iRail `locationY`. */
    val lat: Double,
    /** iRail `locationX`. */
    val lon: Double,
)
