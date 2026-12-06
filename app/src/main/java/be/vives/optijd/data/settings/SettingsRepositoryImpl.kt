package be.vives.optijd.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import be.vives.optijd.domain.model.Settings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** [SettingsRepository] backed by a Preferences DataStore; missing keys fall back to the defaults. */
class SettingsRepositoryImpl(private val dataStore: DataStore<Preferences>) : SettingsRepository {

    override val settings: Flow<Settings> = dataStore.data
        // An unreadable settings file must not crash the app: fall back to the defaults.
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            Settings(
                minTransferMinutes = prefs[MIN_TRANSFER] ?: DEFAULT_MIN_TRANSFER,
                autoLoggingEnabled = prefs[AUTO_LOGGING] ?: true,
            )
        }

    override suspend fun setMinTransfer(minutes: Int) {
        dataStore.edit { it[MIN_TRANSFER] = minutes.coerceIn(0, MAX_MIN_TRANSFER) }
    }

    override suspend fun setAutoLogging(enabled: Boolean) {
        dataStore.edit { it[AUTO_LOGGING] = enabled }
    }

    private companion object {
        val MIN_TRANSFER = intPreferencesKey("min_transfer_minutes")
        val AUTO_LOGGING = booleanPreferencesKey("auto_logging_enabled")
        const val DEFAULT_MIN_TRANSFER = 2
        const val MAX_MIN_TRANSFER = 10
    }
}
