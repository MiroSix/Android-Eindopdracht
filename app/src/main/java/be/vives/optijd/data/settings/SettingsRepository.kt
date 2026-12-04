package be.vives.optijd.data.settings

import be.vives.optijd.domain.model.Settings
import kotlinx.coroutines.flow.Flow

/** Reads and writes the app [Settings]. */
interface SettingsRepository {
    val settings: Flow<Settings>

    /** Values outside 0–10 are clamped to that range. */
    suspend fun setMinTransfer(minutes: Int)
    suspend fun setAutoLogging(enabled: Boolean)
    suspend fun setStationsFetchedAt(epochMillis: Long)
}
