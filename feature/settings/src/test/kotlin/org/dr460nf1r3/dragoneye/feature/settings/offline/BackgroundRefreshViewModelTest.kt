package org.dr460nf1r3.dragoneye.feature.settings.offline

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.kept.RefreshInterval
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.WORK
import org.dr460nf1r3.dragoneye.testing.fakes.FakeOfflineStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BackgroundRefreshViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val store = FakeOfflineStore()

    @Test
    fun `a choice changes only this profile and only this value`() =
        runTest {
            store.updateState(HOME.id) { it.copy(hasStars = true) }
            val viewModel = BackgroundRefreshViewModel(HOME.id.value, store)
            viewModel.change { it.copy(interval = RefreshInterval.DAY) }

            val expected = ProfileOffline(interval = RefreshInterval.DAY, hasStars = true)
            assertEquals(BackgroundRefresh(isPossible = true, choices = expected), viewModel.state.first { it != null })
            assertEquals(ProfileOffline(), store.state(WORK.id).first())
        }

    @Test
    fun `says that nothing is possible while the phone keeps no data`() =
        runTest {
            store.setEnabled(false)

            val state = BackgroundRefreshViewModel(HOME.id.value, store).state
            assertEquals(false, state.first { it != null }?.isPossible)
        }
}
