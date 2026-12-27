package org.dr460nf1r3.dragoneye.surface

import android.content.Intent
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = SurfaceApplication::class)
class SurfaceIntentsTest {
    private val intents by lazy { application.graph.intents() }
    private val nodes = SurfaceDestination.Dashboard(HOME.id, "nodes")

    @Before
    fun install() {
        installLauncherActivity()
    }

    @Test
    fun `an intent opens the app at its destination`() {
        listOf(
            nodes,
            SurfaceDestination.NewSilence,
            SurfaceDestination.Alerts(HOME.id),
            SurfaceDestination.Alerts(null),
        ).forEach { assertEquals(it, intents.open(it).surfaceDestination()) }
        assertEquals(null, intents.open(null).surfaceDestination())
    }

    @Test
    fun `the recent apps do not open the old destination again`() {
        val repeated = intents.open(nodes).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

        assertEquals(null, repeated.surfaceDestination())
    }

    @Test
    fun `an intent of another app without the profile opens nothing`() {
        val incomplete = intents.open(nodes).apply { removeExtra("org.dr460nf1r3.dragoneye.surface.profile") }

        assertEquals(null, incomplete.surfaceDestination())
    }

    @Test
    fun `a new destination of the tile replaces the old one`() {
        val first = intents.pending(SurfaceDestination.Alerts(HOME.id))
        val second = intents.pending(SurfaceDestination.Alerts(OFFICE.id))

        assertEquals(first, second)
        assertNotEquals(first, intents.pending(null))
    }
}
