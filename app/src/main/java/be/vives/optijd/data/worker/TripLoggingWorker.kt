package be.vives.optijd.data.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import be.vives.optijd.OpTijdApplication

/**
 * Hourly background job (spec 06): runs [be.vives.optijd.domain.usecase.RecordTripObservationsUseCase]
 * for the signed-in user. Scheduled and cancelled by [WorkScheduler].
 */
class TripLoggingWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        // WorkManager creates the worker itself, so it takes its dependencies from the one
        // AppContainer instead of a constructor (no custom WorkerFactory needed).
        val container = (applicationContext as OpTijdApplication).container
        val result = container.recordTripObservations()
        // A failed Route is skipped and tried again next run; the log shows why it failed.
        result.failures.forEach { Log.w(TAG, "Logging a Route failed", it) }
        return if (result.retry) Result.retry() else Result.success()
    }

    private companion object {
        const val TAG = "TripLoggingWorker"
    }
}
