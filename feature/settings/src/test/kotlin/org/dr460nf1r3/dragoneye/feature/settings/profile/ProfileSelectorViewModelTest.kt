package org.dr460nf1r3.dragoneye.feature.settings.profile

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.WORK
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertListSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ProfileSelectorViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val activated = mutableListOf<ProfileId>()
    private val stored = FakeProfileStore(HOME, WORK)
    private val store =
        object : ProfileStore by stored {
            override suspend fun activate(id: ProfileId): Outcome<Unit> {
                activated += id
                return stored.activate(id)
            }
        }

    @Test
    fun `only another profile than the active one is a change`() =
        runTest {
            val viewModel = ProfileSelectorViewModel(store, FakeAlertListSettings(), FakeSessions())
            val (home, work) = viewModel.profiles.first { it.isNotEmpty() }

            viewModel.choose(home)
            assertEquals(emptyList<ProfileId>(), activated)

            viewModel.choose(work)
            assertEquals(listOf(WORK.id), activated)
            assertEquals(listOf(false, true), viewModel.profiles.first { it.last().isActive }.map { it.isActive })
        }
}
