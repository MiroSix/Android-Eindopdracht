package be.vives.optijd.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import be.vives.optijd.data.local.OpTijdDatabase
import be.vives.optijd.data.repository.RouteRepository
import be.vives.optijd.data.repository.RouteRepositoryImpl
import be.vives.optijd.data.repository.StationRepository
import be.vives.optijd.data.repository.StationRepositoryImpl
import be.vives.optijd.data.repository.TripObservationRepository
import be.vives.optijd.data.repository.TripObservationRepositoryImpl
import be.vives.optijd.data.settings.SettingsRepository
import be.vives.optijd.data.settings.SettingsRepositoryImpl

// Top-level delegate: DataStore must exist only once per file in the whole process.
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Manual dependency injection: creates and holds the app-wide singletons. */
class AppContainer(context: Context) {

    private val database: OpTijdDatabase =
        Room.databaseBuilder(context.applicationContext, OpTijdDatabase::class.java, "optijd.db").build()

    val stationRepository: StationRepository = StationRepositoryImpl(database.stationDao())
    val routeRepository: RouteRepository = RouteRepositoryImpl(database.routeDao())
    val tripObservationRepository: TripObservationRepository =
        TripObservationRepositoryImpl(database.tripObservationDao())
    val settingsRepository: SettingsRepository =
        SettingsRepositoryImpl(context.applicationContext.settingsDataStore)
}
