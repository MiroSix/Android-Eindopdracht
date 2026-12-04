package be.vives.optijd

import android.app.Application
import be.vives.optijd.di.AppContainer

/**
 * Application entry point. Creates the single [AppContainer] that the rest of the app
 * (activities, ViewModel factories, workers) gets its dependencies from.
 */
class OpTijdApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
