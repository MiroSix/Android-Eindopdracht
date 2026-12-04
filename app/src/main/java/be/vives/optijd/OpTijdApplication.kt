package be.vives.optijd

import android.app.Application
import be.vives.optijd.di.AppContainer
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.initialize

/**
 * Application entry point. Sets up Firebase App Check and creates the single [AppContainer]
 * that the rest of the app (activities, ViewModel factories, workers) gets its dependencies from.
 */
class OpTijdApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // App Check must be installed before any Firebase call, so Auth requests carry a token.
        // appCheckProviderFactory() comes from src/debug or src/release (see that file).
        Firebase.initialize(this)
        Firebase.appCheck.installAppCheckProviderFactory(appCheckProviderFactory())
        container = AppContainer(this)
    }
}
