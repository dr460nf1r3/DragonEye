package org.dr460nf1r3.dragoneye.link

import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.links.SharedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.FullScreenPanelKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileFormKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private val START = DashboardStart(window = TimeWindow(from = "now-3h", to = "now"))

class SharedLinkViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val office = SAMPLE_PROFILE.copy(id = ProfileId("office"), grafanaUrl = "https://office.example/grafana")
    private val guest = office.copy(id = ProfileId("guest"))
    private val profiles = FakeProfileStore(SAMPLE_PROFILE, office)
    private val links = LinkViewModel(profiles)

    @Test
    fun `a shared dashboard opens in the profile that has its server`() =
        runTest {
            links.share("See https://office.example/grafana/d/nodes?from=now-3h&to=now")

            val expected = LinkedScreens(office.id, listOf(DashboardKey("nodes", START)), isAbove = true)
            assertEquals(expected, links.screens.first())
            assertEquals(office, profiles.active.first())
            assertEquals(null, links.shared.value)
        }

    @Test
    fun `a shared panel opens in full screen above its dashboard`() =
        runTest {
            links.share("${SAMPLE_PROFILE.grafanaUrl}/d/nodes/title?viewPanel=panel-12&from=now-3h&to=now")

            val panel = FullScreenPanelKey(uid = "nodes", panel = "12", start = START)
            val expected = LinkedScreens(SAMPLE_PROFILE.id, listOf(DashboardKey("nodes"), panel), isAbove = true)
            assertEquals(expected, links.screens.first())
        }

    @Test
    fun `several profiles with the server wait for the answer of the user`() =
        runTest {
            profiles.save(guest)
            links.share("https://office.example/grafana/d/nodes")

            val link = links.shared.filterNotNull().first() as SharedLink.ToDashboard
            assertEquals(listOf(office, guest), link.profiles)
            assertEquals(null, nextScreens())
            assertEquals("nothing changes before the answer", SAMPLE_PROFILE, profiles.active.first())

            links.openShared(link, guest.id)

            assertEquals(guest.id, links.screens.first().profile)
            assertEquals(guest, profiles.active.first())
            assertEquals(null, links.shared.value)
        }

    @Test
    fun `a text that opens nothing says why and changes nothing`() =
        runTest {
            val texts =
                mapOf(
                    "no link" to SharedLink.Missing,
                    "https://other.example/d/nodes" to SharedLink.OtherServer,
                    "https://office.example/grafana/goto/abc" to SharedLink.Short,
                    "https://office.example/grafana/alerting" to SharedLink.OtherPage,
                )

            texts.forEach { (text, reason) ->
                links.share(text)
                assertEquals(text, reason, links.shared.filterNotNull().first())
                links.closeShared()
            }
            assertEquals(null, nextScreens())
            assertEquals(SAMPLE_PROFILE, profiles.active.first())
        }

    @Test
    fun `the user can add a profile for an unknown server`() =
        runTest {
            links.share("https://other.example/d/nodes")
            links.shared.filterNotNull().first()
            links.addProfile()

            assertEquals(
                LinkedScreens(SAMPLE_PROFILE.id, listOf(ProfileFormKey(id = null)), isAbove = true),
                links.screens.first(),
            )
            assertEquals(null, links.shared.value)
        }

    @Test
    fun `without a profile the form is the one of the first run`() =
        runTest {
            val first = LinkViewModel(FakeProfileStore())
            first.share("https://other.example/d/nodes")
            assertEquals(SharedLink.OtherServer, first.shared.filterNotNull().first())
            first.addProfile()

            val form = ProfileFormKey(id = null, isOnboarding = true)
            assertEquals(LinkedScreens(null, listOf(form), isAbove = true), first.screens.first())
        }

    private suspend fun nextScreens() = withTimeoutOrNull(1_000) { links.screens.first() }
}
