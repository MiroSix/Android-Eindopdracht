package be.vives.optijd.data.remote.irail

import com.squareup.moshi.JsonClass

// Only the iRail fields the app uses. iRail sends numbers and booleans as strings
// ("1733300520", "180", "0"), so they are String here and converted in IRailMappers.

/** Response of `/stations`. */
@JsonClass(generateAdapter = true)
data class StationsDto(val station: List<StationDto> = emptyList())

/** One station; `locationX` is the longitude, `locationY` the latitude. */
@JsonClass(generateAdapter = true)
data class StationDto(
    val id: String,
    val name: String,
    val locationX: String,
    val locationY: String,
)

/** Response of `/connections`. */
@JsonClass(generateAdapter = true)
data class ConnectionsDto(val connection: List<ConnectionDto> = emptyList())

/** One iRail connection: a departure, an arrival and (for a transfer) the vias in between. */
@JsonClass(generateAdapter = true)
data class ConnectionDto(
    val departure: ConnectionStopDto,
    val arrival: ConnectionStopDto,
    /** Absent for a connection without transfers. */
    val vias: ViasDto? = null,
)

/** A departure or arrival of one train at one station. */
@JsonClass(generateAdapter = true)
data class ConnectionStopDto(
    // Nullable (like vehicleinfo below) so one odd entry cannot make the whole list fail to
    // parse; the mapper skips such a connection instead.
    val stationinfo: StationInfoDto? = null,
    /** Scheduled time, epoch seconds. */
    val time: String,
    /** Delay in seconds. */
    val delay: String = "0",
    val platform: String? = null,
    /** "0" or "1". */
    val canceled: String = "0",
    val vehicleinfo: VehicleInfoDto? = null,
)

/** The id of a station inside a connection. */
@JsonClass(generateAdapter = true)
data class StationInfoDto(val id: String)

/** Train name; `shortname` is e.g. "IC 1832". */
@JsonClass(generateAdapter = true)
data class VehicleInfoDto(val shortname: String)

/** The transfer points of a connection. */
@JsonClass(generateAdapter = true)
data class ViasDto(val via: List<ViaDto> = emptyList())

/** One transfer: arrival of the first train and departure of the next train at one station. */
@JsonClass(generateAdapter = true)
data class ViaDto(
    val stationinfo: StationInfoDto? = null,
    val arrival: ConnectionStopDto,
    val departure: ConnectionStopDto,
)
