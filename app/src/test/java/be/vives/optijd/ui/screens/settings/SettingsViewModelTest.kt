package be.vives.optijd.ui.screens.settings

import be.vives.optijd.MainDispatcherRule
import be.vives.optijd.fake.FakeAuthRepository
import be.vives.optijd.fake.FakeSettingsRepository
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val auth = FakeAuthRepository("uid-ann").apply { currentEmail = "ann@example.com" }

    @Test
    fun showsSettingsAndEmail() = runTest {
        val viewModel = SettingsViewModel(settings, auth)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        assertEquals(2, viewModel.uiState.value.minTransferMinutes)
        assertEquals("ann@example.com", viewModel.uiState.value.email)
    }

    @Test
    fun sliderChange_isPersisted() = runTest {
        val viewModel = SettingsViewModel(settings, auth)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        viewModel.onMinTransferChange(5)

        assertEquals(5, settings.settings.value.minTransferMinutes)
        assertEquals(5, viewModel.uiState.value.minTransferMinutes)
    }

    @Test
    fun autoLoggingSwitch_isPersistedAndShown() = runTest {
        val viewModel = SettingsViewModel(settings, auth)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        assertEquals(true, viewModel.uiState.value.autoLoggingEnabled)

        viewModel.onAutoLoggingChange(false)

        assertEquals(false, settings.settings.value.autoLoggingEnabled)
        assertEquals(false, viewModel.uiState.value.autoLoggingEnabled)
    }

    @Test
    fun signOut_signsOut() {
        SettingsViewModel(settings, auth).onSignOut()

        assertNull(auth.currentUserId.value)
    }
}
