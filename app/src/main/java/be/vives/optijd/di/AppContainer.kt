package be.vives.optijd.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import be.vives.optijd.data.auth.AuthRepository
import be.vives.optijd.data.auth.FirebaseAuthRepository
import be.vives.optijd.data.local.OpTijdDatabase
import be.vives.optijd.data.network.ConnectivityObserver
import be.vives.optijd.data.remote.RateLimitInterceptor
import be.vives.optijd.data.remote.UserAgentInterceptor
import be.vives.optijd.data.remote.irail.IRailApi
import be.vives.optijd.data.remote.openmeteo.OpenMeteoApi
import be.vives.optijd.data.repository.JourneyRepository
import be.vives.optijd.data.repository.JourneyRepositoryImpl
import be.vives.optijd.data.repository.RouteRepository
import be.vives.optijd.data.repository.RouteRepositoryImpl
import be.vives.optijd.data.repository.StationRepository
import be.vives.optijd.data.repository.StationRepositoryImpl
import be.vives.optijd.data.repository.TripObservationRepository
import be.vives.optijd.data.repository.TripObservationRepositoryImpl
import be.vives.optijd.data.repository.WeatherRepository
import be.vives.optijd.data.repository.WeatherRepositoryImpl
import be.vives.optijd.data.settings.SettingsRepository
import be.vives.optijd.data.settings.SettingsRepositoryImpl
import be.vives.optijd.data.worker.WorkScheduler
import be.vives.optijd.domain.risk.ChronicLatenessCalculator
import be.vives.optijd.domain.risk.LiveDelayEstimator
import be.vives.optijd.domain.risk.TransferRiskCalculator
import be.vives.optijd.domain.risk.WeatherImpactCalculator
import be.vives.optijd.domain.usecase.GetSafestDepartureUseCase
import be.vives.optijd.domain.usecase.RecordTripObservationsUseCase
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.squareup.moshi.Moshi
import kotlinx.coroutines.flow.Flow
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.time.Clock
import java.time.ZoneId

// Top-level delegate: DataStore must exist only once per file in the whole process.
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Manual dependency injection: creates and holds the app-wide singletons. */
class AppContainer(context: Context) {

    /** "Now" for repositories and ViewModels; Belgian time, so tests can pass a fixed clock instead. */
    val clock: Clock = Clock.system(ZoneId.of("Europe/Brussels"))

    private val database: OpTijdDatabase =
        Room.databaseBuilder(context.applicationContext, OpTijdDatabase::class.java, "optijd.db").build()

    // One OkHttpClient and one Moshi, shared by both APIs.
    private val okHttpClient = OkHttpClient.Builder().addInterceptor(UserAgentInterceptor()).build()
    private val moshi = Moshi.Builder().build()

    private fun retrofit(baseUrl: String, client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    // iRail allows 3 requests per second: 350 ms between requests keeps a small margin.
    // newBuilder() shares the connection pool and threads of the one client, so iRail just adds
    // the throttle and Open-Meteo is not slowed down.
    private val iRailClient = okHttpClient.newBuilder().addInterceptor(RateLimitInterceptor(350)).build()

    private val iRailApi: IRailApi = retrofit("https://api.irail.be/", iRailClient).create(IRailApi::class.java)
    private val openMeteoApi: OpenMeteoApi =
        retrofit("https://api.open-meteo.com/", okHttpClient).create(OpenMeteoApi::class.java)

    val authRepository: AuthRepository = FirebaseAuthRepository(Firebase.auth)

    val settingsRepository: SettingsRepository =
        SettingsRepositoryImpl(context.applicationContext.settingsDataStore)
    val stationRepository: StationRepository =
        StationRepositoryImpl(database.stationDao(), iRailApi, settingsRepository, clock)
    val routeRepository: RouteRepository = RouteRepositoryImpl(database.routeDao())
    val tripObservationRepository: TripObservationRepository =
        TripObservationRepositoryImpl(database.tripObservationDao())
    val journeyRepository: JourneyRepository = JourneyRepositoryImpl(iRailApi, clock)
    val weatherRepository: WeatherRepository = WeatherRepositoryImpl(openMeteoApi, clock)

    /** True while the device has a working internet connection. */
    val isOnline: Flow<Boolean> = ConnectivityObserver(context.applicationContext).isOnline

    /** The risk engine (spec 03): pure domain classes, shared by Route Detail and Insights. */
    val getSafestDeparture: GetSafestDepartureUseCase = TransferRiskCalculator().let { transferRisk ->
        GetSafestDepartureUseCase(
            transferRisk = transferRisk,
            weather = WeatherImpactCalculator(),
            live = LiveDelayEstimator(transferRisk),
            chronic = ChronicLatenessCalculator(),
            clock = clock,
        )
    }

    /** Background logging (spec 06): the job the TripLoggingWorker runs, and its on/off switch. */
    val recordTripObservations = RecordTripObservationsUseCase(
        authRepository = authRepository,
        routeRepository = routeRepository,
        tripObservationRepository = tripObservationRepository,
        journeyRepository = journeyRepository,
        weatherRepository = weatherRepository,
        settingsRepository = settingsRepository,
        clock = clock,
    )
    val workScheduler = WorkScheduler(context.applicationContext)
}
