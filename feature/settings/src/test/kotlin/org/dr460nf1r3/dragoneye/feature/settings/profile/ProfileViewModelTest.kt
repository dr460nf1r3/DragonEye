package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.lifecycle.viewModelScope
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.ALERTS
import org.dr460nf1r3.dragoneye.feature.settings.CancellableProfileStore
import org.dr460nf1r3.dragoneye.feature.settings.ClosingSessions
import org.dr460nf1r3.dragoneye.feature.settings.DRAGON
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.LOGS
import org.dr460nf1r3.dragoneye.feature.settings.MAIN_PROMETHEUS
import org.dr460nf1r3.dragoneye.feature.settings.OLD_PROMETHEUS
import org.dr460nf1r3.dragoneye.feature.settings.WORK
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.FakeStorageKey
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ProfileViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val sessions = FakeSessions()
    private val catalog =
        FakeDashboardCatalog().apply { sources += listOf(LOGS, OLD_PROMETHEUS, MAIN_PROMETHEUS, ALERTS) }
    private val loaded =
        SourcesState.Loaded(
            prometheus = listOf(OLD_PROMETHEUS, MAIN_PROMETHEUS),
            alertmanager = listOf(ALERTS),
            loki = listOf(LOGS),
        )

    @Test
    fun `the data sources appear after the login`() =
        runTest {
            viewModel(FakeProfileStore(WORK, HOME)).state.test {
                assertEquals(
                    content(SessionState.SignedOut, SourcesState.SignedOut),
                    awaitSettled(),
                )

                sessions.setState(HOME.id, DRAGON)

                assertEquals(content(DRAGON, loaded), awaitSettled())
            }
        }

    @Test
    fun `a new profile gets the default data sources`() =
        runTest {
            val profiles = FakeProfileStore(HOME.copy(prometheusUid = "", alertmanagerUid = null, lokiUid = null))
            sessions.setState(HOME.id, DRAGON)

            viewModel(profiles).state.test { awaitSettled() }

            assertEquals(HOME, profiles.profiles.first().single())
        }

    @Test
    fun `the choice of the user stays`() =
        runTest {
            val profiles = FakeProfileStore(HOME)
            sessions.setState(HOME.id, DRAGON)
            val viewModel = viewModel(profiles)

            viewModel.change(ProfileAction.ChoosePrometheus(OLD_PROMETHEUS.uid))
            viewModel.change(ProfileAction.ChooseAlertmanager(null))
            viewModel.state.test { awaitSettled() }

            assertEquals(
                HOME.copy(prometheusUid = OLD_PROMETHEUS.uid, alertmanagerUid = null),
                profiles.profiles.first().single(),
            )
        }

    @Test
    fun `a second fast choice keeps the first one`() =
        runTest {
            val profiles = FakeProfileStore(HOME)
            val disk = SlowProfileStore(profiles)
            val viewModel = viewModel(disk)

            viewModel.change(ProfileAction.ChoosePrometheus(OLD_PROMETHEUS.uid))
            viewModel.change(ProfileAction.ChooseAlertmanager(null))
            disk.readiness.complete(Unit)

            assertEquals(
                HOME.copy(prometheusUid = OLD_PROMETHEUS.uid, alertmanagerUid = null),
                profiles.profiles.first().single(),
            )
        }

    @Test
    fun `a failed request for the data sources can be repeated`() =
        runTest {
            sessions.setState(HOME.id, DRAGON)
            catalog.error = StackError.Unreachable
            val viewModel = viewModel(FakeProfileStore(HOME))
            viewModel.state.test {
                assertEquals(SourcesState.Failed(StackError.Unreachable), awaitSettled().sources)

                catalog.error = null
                viewModel.reloadSources()

                assertEquals(loaded, awaitSettled().sources)
            }
        }

    @Test
    fun `a deleted profile has no session`() =
        runTest {
            val profiles = FakeProfileStore(HOME, WORK)
            sessions.setState(HOME.id, DRAGON)
            val viewModel = viewModel(profiles)

            viewModel.delete()

            assertEquals(ProfileState.Deleted, viewModel.state.first { it != ProfileState.Loading })
            assertEquals(SessionState.SignedOut, sessions.state(HOME.id).first())
            assertEquals(listOf(WORK), profiles.profiles.first())
        }

    @Test
    fun `a delete ends also when the end of the session closes the screen`() =
        runTest {
            val profiles = FakeProfileStore(HOME, WORK)
            sessions.setState(HOME.id, DRAGON)
            lateinit var viewModel: ProfileViewModel
            val closing = ClosingSessions(sessions) { viewModel.viewModelScope.cancel() }
            viewModel = viewModel(CancellableProfileStore(profiles), closing)

            viewModel.delete()

            assertEquals(listOf(WORK), profiles.profiles.first())
        }

    @Test
    fun `a data source that the phone cannot keep is a problem until the next choice`() =
        runTest {
            val profiles = FakeProfileStore(HOME).apply { error = StackError.StorageFailed }
            val viewModel = viewModel(profiles)
            viewModel.state.test {
                awaitSettled()

                viewModel.change(ProfileAction.ChooseLoki(null))
                assertEquals(StackError.StorageFailed, awaitSettled { it.problem != null }.problem)

                profiles.error = null
                viewModel.change(ProfileAction.ChooseLoki(null))
                assertEquals(null, awaitSettled { it.problem == null }.profile.lokiUid)
            }
        }

    @Test
    fun `the user can switch to the profile and sign out`() =
        runTest {
            sessions.setState(HOME.id, DRAGON)
            val viewModel = viewModel(FakeProfileStore(WORK, HOME))
            viewModel.state.test {
                awaitSettled()

                viewModel.activate()
                assertEquals(true, awaitSettled().isActive)

                viewModel.signOut()
                assertEquals(SessionState.SignedOut, awaitSettled { it.session is SessionState.SignedOut }.session)
            }
        }

    @Test
    fun `a login that cannot be deleted from the phone ends nevertheless, and the screen says it`() =
        runTest {
            sessions.setState(HOME.id, DRAGON)
            val viewModel = viewModel(FakeProfileStore(HOME))
            sessions.signOutError = StackError.StorageFailed

            viewModel.signOut()

            val state = viewModel.content()
            assertEquals(SessionState.SignedOut to StackError.StorageFailed, state.session to state.problem)
        }

    @Test
    fun `a login that cannot be deleted from the phone does not keep the profile`() =
        runTest {
            val profiles = FakeProfileStore(HOME)
            val viewModel = viewModel(profiles)
            sessions.signOutError = StackError.StorageFailed
            viewModel.delete()

            assertEquals(emptyList<Profile>(), profiles.profiles.first())
        }

    private suspend fun ProfileViewModel.content() = state.first { it is ProfileState.Content } as ProfileState.Content

    private fun content(
        session: SessionState,
        sources: SourcesState,
    ) = ProfileState.Content(profile = HOME, isActive = false, session = session, sources = sources)

    private fun viewModel(
        profiles: ProfileStore,
        sessions: Sessions = this.sessions,
    ) = ProfileViewModel(
        id = HOME.id.value,
        profiles = profiles,
        sessions = sessions,
        catalog = catalog,
        storageKey = FakeStorageKey(),
    )

    // Skips the states in between, for example the one that has the session but not yet its data sources.
    private suspend fun ReceiveTurbine<ProfileState>.awaitSettled(
        isExpected: (ProfileState.Content) -> Boolean = { true },
    ): ProfileState.Content {
        var state = awaitItem()
        while (state !is ProfileState.Content || !state.isSettled() || !isExpected(state)) state = awaitItem()
        return state
    }

    private fun ProfileState.Content.isSignedOut() = session == SessionState.SignedOut

    private fun ProfileState.Content.isSettled() =
        sources !is SourcesState.Loading &&
            isSignedOut() == (sources == SourcesState.SignedOut)

    /** Each write waits until the disk is ready. */
    private class SlowProfileStore(
        private val store: ProfileStore,
    ) : ProfileStore by store {
        val readiness = CompletableDeferred<Unit>()

        override suspend fun save(profile: Profile): Outcome<Unit> {
            readiness.await()
            return store.save(profile)
        }

        override suspend fun update(
            id: ProfileId,
            change: (Profile) -> Profile,
        ): Outcome<Profile?> {
            readiness.await()
            return store.update(id, change)
        }
    }
}
