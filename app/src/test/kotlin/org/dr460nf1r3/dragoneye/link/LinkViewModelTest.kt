package org.dr460nf1r3.dragoneye.link

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LinkViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val office = SAMPLE_PROFILE.copy(id = ProfileId("office"))
    private val profiles = FakeProfileStore(SAMPLE_PROFILE, office)
    private val links = LinkViewModel(profiles)

    @Test
    fun `a dashboard opens above the list in its own profile`() =
        runTest {
            links.open(SurfaceDestination.Dashboard(office.id, "nodes"))

            assertEquals(listOf(DashboardListKey, DashboardKey("nodes")), links.screens.first())
            assertEquals(office, profiles.active.first())
        }

    @Test
    fun `the alerts and a new silence open in the active profile`() =
        runTest {
            links.open(SurfaceDestination.Alerts(null))
            assertEquals(listOf(AlertListKey()), links.screens.first())

            links.open(SurfaceDestination.NewSilence)
            assertEquals(listOf(AlertListKey(), SilenceFormKey()), links.screens.first())
        }

    @Test
    fun `a deleted profile opens nothing`() =
        runTest {
            links.open(SurfaceDestination.Alerts(ProfileId("deleted")))
            advanceUntilIdle()

            assertEquals(null, withTimeoutOrNull(1_000) { links.screens.first() })
            assertEquals(SAMPLE_PROFILE, profiles.active.first())
        }
}
