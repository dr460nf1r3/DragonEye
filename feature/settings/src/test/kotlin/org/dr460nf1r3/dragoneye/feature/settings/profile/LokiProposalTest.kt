package org.dr460nf1r3.dragoneye.feature.settings.profile

import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.feature.settings.ALERTS
import org.dr460nf1r3.dragoneye.feature.settings.DRAGON
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.LOGS
import org.dr460nf1r3.dragoneye.feature.settings.MAIN_PROMETHEUS
import org.dr460nf1r3.dragoneye.feature.settings.OLD_LOGS
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.FakeStorageKey
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** A profile from before the logs already has a Prometheus data source, so Loki has a proposal of its own. */
class LokiProposalTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val undecided = HOME.copy(lokiUid = null)

    @Test
    fun `a profile from before the logs gets a proposal and keeps its other data sources`() =
        runTest {
            val old = undecided.copy(prometheusUid = "mine", alertmanagerUid = null)

            assertEquals(old.copy(lokiUid = LOGS.uid), old.afterLoading(MAIN_PROMETHEUS, ALERTS, LOGS, OLD_LOGS))
        }

    @Test
    fun `the default data source goes before the first one`() =
        runTest {
            val default = LOGS.copy(uid = "default", isDefault = true)

            assertEquals("default", undecided.afterLoading(MAIN_PROMETHEUS, LOGS, default).lokiUid)
        }

    @Test
    fun `the data source that the user chose stays`() =
        runTest {
            val chosen = HOME.copy(lokiUid = OLD_LOGS.uid)

            assertEquals(chosen, chosen.afterLoading(MAIN_PROMETHEUS, LOGS.copy(isDefault = true), OLD_LOGS))
        }

    @Test
    fun `the choice to have no logs stays`() =
        runTest {
            val profiles = FakeProfileStore(HOME)
            val viewModel = viewModel(profiles, MAIN_PROMETHEUS, LOGS)

            viewModel.change(ProfileAction.ChooseLoki(null))

            assertEquals(HOME.copy(lokiUid = null, isLokiDeclined = true), profiles.afterLoading(viewModel))
        }

    @Test
    fun `a data source ends the choice to have no logs`() =
        runTest {
            val profiles = FakeProfileStore(undecided.copy(isLokiDeclined = true))
            val viewModel = viewModel(profiles, MAIN_PROMETHEUS, LOGS, OLD_LOGS)

            viewModel.change(ProfileAction.ChooseLoki(OLD_LOGS.uid))

            assertEquals(HOME.copy(lokiUid = OLD_LOGS.uid), profiles.afterLoading(viewModel))
        }

    @Test
    fun `a Grafana without Loki leaves the proposal for a later time`() =
        runTest {
            val profiles = FakeProfileStore(undecided)
            assertEquals(undecided, profiles.afterLoading(viewModel(profiles, MAIN_PROMETHEUS)))

            assertEquals(HOME, profiles.afterLoading(viewModel(profiles, MAIN_PROMETHEUS, LOGS)))
        }

    @Test
    fun `a new choice does not load the data sources again`() =
        runTest {
            val viewModel = viewModel(FakeProfileStore(HOME), MAIN_PROMETHEUS, LOGS, OLD_LOGS)
            viewModel.state.test {
                var state = awaitItem()
                while (!state.isLoaded()) state = awaitItem()

                viewModel.change(ProfileAction.ChooseLoki(OLD_LOGS.uid))
                assertEquals(true, awaitItem().isLoaded())

                viewModel.change(ProfileAction.ChooseLoki(null))
                assertEquals(true, awaitItem().isLoaded())
            }
        }

    private fun ProfileState.isLoaded() = this is ProfileState.Content && sources is SourcesState.Loaded

    private suspend fun Profile.afterLoading(vararg sources: DataSource): Profile {
        val profiles = FakeProfileStore(this)
        return profiles.afterLoading(viewModel(profiles, *sources))
    }

    private suspend fun FakeProfileStore.afterLoading(viewModel: ProfileViewModel): Profile {
        viewModel.state.first { it.isLoaded() }
        return profiles.first().single()
    }

    private fun viewModel(
        profiles: FakeProfileStore,
        vararg sources: DataSource,
    ) = ProfileViewModel(
        id = HOME.id.value,
        profiles = profiles,
        sessions = FakeSessions().apply { setState(HOME.id, DRAGON) },
        catalog = FakeDashboardCatalog().apply { this.sources += sources },
        storageKey = FakeStorageKey(),
    )
}
