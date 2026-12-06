package be.vives.optijd

import android.app.Application
import be.vives.optijd.di.AppContainer
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.initialize
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Application entry point. Sets up Firebase App Check, creates the single [AppContainer]
 * that the rest of the app (activities, ViewModel factories, workers) gets its dependencies from,
 * and keeps the background logging worker in step with sign-in and the auto-logging setting.
 */
class OpTijdApplication : Application() {

    lateinit var container: AppContainer
        private set

    // Lives as long as the process; nothing here needs to be cancelled.
    private val applicationScope = MainScope()

    override fun onCreate() {
        super.onCreate()
        // App Check must be installed before any Firebase call, so Auth requests carry a token.
        // appCheckProviderFactory() comes from src/debug or src/release (see that file).
        Firebase.initialize(this)
        Firebase.appCheck.installAppCheckProviderFactory(appCheckProviderFactory())
        container = AppContainer(this)
        keepWorkerScheduled()
    }

    /**
     * Spec 06: the worker runs only while a user is signed in and auto-logging is on. Watching both
     * here covers app start, sign-in, sign-out and the Settings switch in one place.
     */
    private fun keepWorkerScheduled() {
        applicationScope.launch {
            combine(container.authRepository.currentUserId, container.settingsRepository.settings) { userId, settings ->
                userId != null && settings.autoLoggingEnabled
            }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) container.workScheduler.schedule() else container.workScheduler.cancel()
                }
        }
    }
}
