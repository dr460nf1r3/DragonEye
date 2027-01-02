package org.dr460nf1r3.dragoneye.link

import android.app.PendingIntent
import android.content.Intent
import org.dr460nf1r3.dragoneye.MainActivity
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ActivityLinksTest {
    private val links = ActivityLinks(RuntimeEnvironment.getApplication())
    private val home = ProfileId("home")
    private val node = mapOf("job" to "node", "zone" to "eu")
    private val nodes = SurfaceDestination.Dashboard(home, "nodes")
    private val cpu = SurfaceDestination.PanelPage(home, "nodes", PanelKey("7"))
    private val destinations =
        listOf(
            nodes,
            cpu,
            SurfaceDestination.NewSilence,
            SurfaceDestination.Alerts(home),
            SurfaceDestination.Alerts(null),
        )
    private val disk = NotificationKey("disk")
    private val notifications =
        listOf(
            links.open(home, node),
            links.open(home, null),
            links.openSilences(home),
            links.openInvestigation(home, disk),
        )
    private val PendingIntent.intent: Intent get() = shadowOf(this).savedIntent

    @Test
    fun `a notification leads to its group, an error to the profile, and a silence to the silences`() {
        assertEquals(Link.Group(home, node), links.open(home, node).intent.link())
        assertEquals("a group without labels", Link.Group(home, emptyMap()), links.open(home, emptyMap()).intent.link())
        assertEquals(Link.Problem(home), links.open(home, labels = null).intent.link())
        assertEquals(Link.Silences(home), links.openSilences(home).intent.link())
    }

    @Test
    fun `a notification with a verdict leads to the investigation of its group`() {
        assertEquals(Link.Investigation(home, disk), links.openInvestigation(home, disk).intent.link())
    }

    @Test
    fun `a surface leads to its destination, and without one to the app`() {
        destinations.forEach { assertEquals(Link.Surface(it), links.open(it).link()) }

        assertNull(links.open(null).link())
        assertEquals(Intent.ACTION_MAIN, links.open(null).action)
    }

    @Test
    fun `each notification has its own link that no other app can change`() {
        val all =
            listOf(
                links.open(home, node),
                links.open(home, node + ("job" to "web")),
                links.open(home, labels = null),
                links.open(home, emptyMap()),
                links.open(ProfileId("office"), node),
                links.openSilences(home),
                links.openSilences(ProfileId("office")),
                links.openInvestigation(home, disk),
                links.openInvestigation(home, NotificationKey("memory")),
                links.openInvestigation(ProfileId("office"), disk),
            )

        assertEquals(all.size, all.toSet().size)
        assertEquals("the order of the labels", all.first(), links.open(home, node.toSortedMap(reverseOrder())))
        assertTrue(all.all { it.isImmutable })
    }

    @Test
    fun `Android can tell two surfaces from each other`() {
        val office = links.open(nodes.copy(profile = ProfileId("office")))

        assertFalse(office.filterEquals(links.open(nodes)))
        assertTrue(links.open(nodes).filterEquals(links.open(nodes)))
        assertFalse(links.open(cpu).filterEquals(links.open(cpu.copy(panel = PanelKey("8")))))
    }

    @Test
    fun `each link opens the activity with the lock`() {
        val all = destinations.map(links::open) + links.open(null) + notifications.map { it.intent }

        assertEquals(setOf(MainActivity::class.java.name), all.map { it.component?.className }.toSet())
    }

    @Test
    fun `a start from the recent apps does not repeat a link`() {
        val all = destinations.map(links::open) + notifications.map { it.intent }

        all.forEach { assertNull(Intent(it).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY).link()) }
    }

    @Test
    fun `an intent of another app without the profile opens nothing`() {
        (notifications.map { it.intent } + links.open(nodes)).forEach {
            assertNull(Intent(it).apply { removeExtra("org.dr460nf1r3.dragoneye.link.profile") }.link())
        }
        assertNull(Intent(links.open(home, node).intent).setAction(Intent.ACTION_MAIN).link())
    }
}
