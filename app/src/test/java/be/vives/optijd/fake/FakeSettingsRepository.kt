package be.vives.optijd.fake

import be.vives.optijd.data.settings.SettingsRepository
import be.vives.optijd.domain.model.Settings
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory [SettingsRepository] for unit tests; starts with the real defaults. */
class FakeSettingsRepository(
    initial: Settings = Settings(minTransferMinutes = 2, autoLoggingEnabled = true, stationsFetchedAt = 0L),
) : SettingsRepository {

    override val settings = MutableStateFlow(initial)

    override suspend fun setMinTransfer(minutes: Int) {
        settings.value = settings.value.copy(minTransferMinutes = minutes.coerceIn(0, 10))
    }

    override suspend fun setAutoLogging(enabled: Boolean) {
        settings.value = settings.value.copy(autoLoggingEnabled = enabled)
    }

    override suspend fun setStationsFetchedAt(epochMillis: Long) {
        settings.value = settings.value.copy(stationsFetchedAt = epochMillis)
    }
}
