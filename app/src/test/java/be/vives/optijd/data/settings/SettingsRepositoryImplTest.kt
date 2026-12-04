package be.vives.optijd.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import be.vives.optijd.domain.model.Settings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class SettingsRepositoryImplTest {

    private val repository = SettingsRepositoryImpl(InMemoryPreferencesDataStore())

    @Test
    fun settings_withEmptyStore_areTheDefaults() = runTest {
        assertEquals(
            Settings(minTransferMinutes = 2, autoLoggingEnabled = true, stationsFetchedAt = 0L),
            repository.settings.first(),
        )
    }

    @Test
    fun setters_persistTheirValue() = runTest {
        repository.setMinTransfer(5)
        repository.setAutoLogging(false)
        repository.setStationsFetchedAt(1_733_300_520_000)

        assertEquals(
            Settings(minTransferMinutes = 5, autoLoggingEnabled = false, stationsFetchedAt = 1_733_300_520_000),
            repository.settings.first(),
        )
    }

    @Test
    fun setMinTransfer_outsideZeroToTen_isClamped() = runTest {
        repository.setMinTransfer(25)
        assertEquals(10, repository.settings.first().minTransferMinutes)

        repository.setMinTransfer(-3)
        assertEquals(0, repository.settings.first().minTransferMinutes)
    }

    @Test
    fun settings_whenTheFileCannotBeRead_fallBackToTheDefaults() = runTest {
        val unreadable = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("corrupt file") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) =
                throw IOException("corrupt file")
        }

        assertEquals(
            Settings(minTransferMinutes = 2, autoLoggingEnabled = true, stationsFetchedAt = 0L),
            SettingsRepositoryImpl(unreadable).settings.first(),
        )
    }
}
