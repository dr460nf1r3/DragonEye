package org.dr460nf1r3.dragoneye.feature.settings.overview

import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.feature.settings.DRAGON
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.WORK
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val sessions = FakeSessions()
    private val appLock = FakeAppLockSettings()
    private var hasScreenLock = true

    @Test
    fun `each profile has its own session`() =
        runTest {
            sessions.setState(WORK.id, DRAGON)

            val profiles = content(viewModel(FakeProfileStore(HOME, WORK))).profiles

            assertEquals(
                listOf(
                    ProfileSummary(id = HOME.id, name = "Home", isActive = true, session = SessionState.SignedOut),
                    ProfileSummary(id = WORK.id, name = "Work", isActive = false, session = DRAGON),
                ),
                profiles,
            )
        }

    @Test
    fun `an app without a profile still has its settings`() =
        runTest {
            assertEquals(SettingsState.Content(emptyList(), AppLockOption.OFF), content(viewModel(FakeProfileStore())))
        }

    @Test
    fun `the app lock needs a screen lock`() =
        runTest {
            hasScreenLock = false
            val viewModel = viewModel(FakeProfileStore())
            assertEquals(AppLockOption.UNAVAILABLE, content(viewModel).appLock)

            hasScreenLock = true
            viewModel.checkScreenLock()
            val updated = viewModel.contents().first { it.appLock != AppLockOption.UNAVAILABLE }
            assertEquals(AppLockOption.OFF, updated.appLock)

            viewModel.setAppLock(isEnabled = true)
            assertEquals(true, appLock.enabled.value)
        }

    @Test
    fun `the user can always switch the app lock off`() =
        runTest {
            appLock.setEnabled(true)
            hasScreenLock = false

            assertEquals(AppLockOption.ON, content(viewModel(FakeProfileStore())).appLock)
        }

    private fun viewModel(profiles: FakeProfileStore) = SettingsViewModel(profiles, sessions, appLock) { hasScreenLock }

    private suspend fun content(viewModel: SettingsViewModel) = viewModel.contents().first()

    private fun SettingsViewModel.contents() = state.filterIsInstance<SettingsState.Content>()
}
