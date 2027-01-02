package org.dr460nf1r3.dragoneye.link

import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.assistant.navigation.InvestigationKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.FullScreenPanelKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceListKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val DISK = Fingerprint("00000000000000a1")

class LinkViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val office = SAMPLE_PROFILE.copy(id = ProfileId("office"))
    private val profiles = FakeProfileStore(SAMPLE_PROFILE, office)
    private val links = LinkViewModel(profiles)

    @Test
    fun `a dashboard opens above the list in its own profile`() =
        runTest {
            links.open(Link.Surface(SurfaceDestination.Dashboard(office.id, "nodes")))

            assertEquals(replacing(office, DashboardListKey, DashboardKey("nodes")), links.screens.first())
            assertEquals(office, profiles.active.first())
        }

    @Test
    fun `the alerts and a new silence open in the active profile`() =
        runTest {
            links.open(Link.Surface(SurfaceDestination.Alerts(null)))
            assertEquals(replacing(SAMPLE_PROFILE, AlertListKey()), links.screens.first())

            links.open(Link.Surface(SurfaceDestination.NewSilence))
            assertEquals(replacing(SAMPLE_PROFILE, AlertListKey(), SilenceFormKey()), links.screens.first())
            assertEquals(SAMPLE_PROFILE, profiles.active.first())
        }

    @Test
    fun `the alerts of a widget open in its own profile`() =
        runTest {
            links.open(Link.Surface(SurfaceDestination.Alerts(office.id)))

            assertEquals(replacing(office, AlertListKey()), links.screens.first())
            assertEquals(office, profiles.active.first())
        }

    @Test
    fun `a notification opens the alerts of its group or the profile above the open screens`() =
        runTest {
            val job = AlertListKey(listOf(LabelMatcher(name = "job", value = "node")))

            links.open(Link.Group(office.id, mapOf("job" to "node")))
            links.open(Link.Problem(office.id))

            assertEquals(LinkedScreens(office.id, listOf(job), isAbove = true), links.screens.first())
            assertEquals(LinkedScreens(office.id, listOf(ProfileKey("office")), isAbove = true), links.screens.first())
            assertEquals(office, profiles.active.first())
        }

    @Test
    fun `the notification of a silence opens the silences of its profile above the open screens`() =
        runTest {
            links.open(Link.Silences(office.id))

            assertEquals(LinkedScreens(office.id, listOf(SilenceListKey), isAbove = true), links.screens.first())
            assertEquals(office, profiles.active.first())
        }

    @Test
    fun `a notification with a verdict opens its investigation above the open screens`() =
        runTest {
            links.open(Link.Investigation(office.id, NotificationKey("disk")))

            val expected = LinkedScreens(office.id, listOf(InvestigationKey("disk")), isAbove = true)
            assertEquals(expected, links.screens.first())
            assertEquals(office, profiles.active.first())
        }

    /** Each app and each web page can open the address of the watch, so a form must stay below. */
    @Test
    fun `the watch opens the alerts or one of them above the open screens`() =
        runTest {
            links.open(Link.Watch(PhoneTarget(office.id, alert = null)))
            links.open(Link.Watch(PhoneTarget(office.id, DISK)))

            assertEquals(LinkedScreens(office.id, listOf(AlertListKey()), isAbove = true), links.screens.first())
            assertEquals(
                LinkedScreens(office.id, listOf(AlertListKey(), AlertKey(DISK.value)), isAbove = true),
                links.screens.first(),
            )
            assertEquals(office, profiles.active.first())
        }

    @Test
    fun `a deleted profile opens nothing`() =
        runTest {
            val deleted = ProfileId("deleted")
            links.open(Link.Surface(SurfaceDestination.Alerts(deleted)))
            links.open(Link.Group(deleted, emptyMap()))
            links.open(Link.Investigation(deleted, NotificationKey("disk")))
            links.open(Link.Problem(deleted))
            links.open(Link.Silences(deleted))
            links.open(Link.Watch(PhoneTarget(deleted, DISK)))

            assertEquals(null, screenOf(links))
            assertEquals(SAMPLE_PROFILE, profiles.active.first())
        }

    @Test
    fun `a chart opens in full screen above its dashboard`() =
        runTest {
            links.open(Link.Surface(SurfaceDestination.PanelPage(office.id, "nodes", PanelKey("7"))))

            val panel = FullScreenPanelKey(uid = "nodes", panel = "7")
            val expected = replacing(office, DashboardListKey, DashboardKey("nodes"), panel)
            assertEquals(expected, links.screens.first())
        }

    @Test
    fun `a new silence needs a profile`() =
        runTest {
            val withoutProfile = LinkViewModel(FakeProfileStore())
            withoutProfile.open(Link.Surface(SurfaceDestination.NewSilence))

            assertEquals(null, screenOf(withoutProfile))
        }

    @Test
    fun `a screen of another profile opens above the open ones after its profile is the active one`() =
        runTest {
            links.openAbove(office.id, AlertKey(DISK.value))

            val expected = LinkedScreens(office.id, listOf(AlertKey(DISK.value)), isAbove = true)
            assertEquals(expected, links.screens.first())
            assertEquals(office, profiles.active.first())
        }

    /** The screen would wait for its profile, and open when the user chooses that profile much later. */
    @Test
    fun `a profile that the phone cannot activate opens nothing`() =
        runTest {
            val full =
                object : ProfileStore by profiles {
                    override suspend fun activate(id: ProfileId) = Outcome.Failure(StackError.StorageFailed)
                }
            val links = LinkViewModel(full)

            links.openAbove(office.id, AlertKey(DISK.value))

            assertEquals(null, screenOf(links))
        }

    @Test
    fun `an address of a dashboard of the active Grafana opens above the open screens`() =
        runTest {
            val dashboards = "${SAMPLE_PROFILE.grafanaUrl}/d/nodes"

            assertTrue("It does not open in the app", links.openDashboard("$dashboards/title?from=now-3h&to=now"))
            val start = DashboardStart(window = TimeWindow(from = "now-3h", to = "now"))
            val expected = LinkedScreens(SAMPLE_PROFILE.id, listOf(DashboardKey("nodes", start)), isAbove = true)
            assertEquals(expected, links.screens.first())

            val others =
                listOf(
                    "https://other.example/d/nodes",
                    "${SAMPLE_PROFILE.grafanaUrl}/alerting/list",
                    "$dashboards?viewPanel=2",
                    "",
                )
            assertEquals(others.map { false }, others.map { links.openDashboard(it) })
            assertEquals(null, screenOf(links))
        }

    @Test
    fun `an address opens nothing in the app without a profile`() =
        runTest {
            assertFalse(LinkViewModel(FakeProfileStore()).openDashboard("https://grafana.example.org/d/nodes"))
        }

    private fun replacing(
        profile: Profile,
        vararg screens: NavKey,
    ) = LinkedScreens(profile.id, screens.toList(), isAbove = false)

    private suspend fun screenOf(links: LinkViewModel) = withTimeoutOrNull(1_000) { links.screens.first() }
}
