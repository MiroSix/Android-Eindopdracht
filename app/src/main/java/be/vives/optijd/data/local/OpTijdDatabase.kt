package be.vives.optijd.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/** The app's Room database: cached Stations, the users' Routes and their Trip Observations. */
@Database(
    entities = [StationEntity::class, RouteEntity::class, TripObservationEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class OpTijdDatabase : RoomDatabase() {
    abstract fun stationDao(): StationDao
    abstract fun routeDao(): RouteDao
    abstract fun tripObservationDao(): TripObservationDao
}
