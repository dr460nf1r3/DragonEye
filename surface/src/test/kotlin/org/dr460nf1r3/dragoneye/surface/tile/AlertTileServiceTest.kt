package org.dr460nf1r3.dragoneye.surface.tile

import android.content.Intent
import android.os.Looper
import android.service.quicksettings.Tile
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.dr460nf1r3.dragoneye.surface.HOME
import org.dr460nf1r3.dragoneye.surface.OFFICE
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.installLauncherActivity
import org.dr460nf1r3.dragoneye.surface.readBefore
import org.dr460nf1r3.dragoneye.surface.stored
import org.dr460nf1r3.dragoneye.surface.surfaceDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(application = SurfaceApplication::class, shadows = [ShadowTile::class])
class AlertTileServiceTest {
    private val graph get() = application.graph
    private val service by lazy { Robolectric.setupService(AlertTileService::class.java) }
    private val tile get() = service.qsTile
    private val firing = AlertCounts(mapOf(AlertSeverity.CRITICAL to 1, AlertSeverity.INFO to 2))

    @Before
    fun install() {
        installLauncherActivity()
    }

    @Test
    fun `shows the current count and is on while an alert fires`() {
        store(firing)

        service.onStartListening()

        assertEquals("Firing alerts", tile.label)
        assertEquals("3 firing", tile.subtitle)
        assertEquals(Tile.STATE_ACTIVE, tile.state)
        assertEquals(0, graph.surfaceWork().refreshes)
    }

    @Test
    fun `an old count has its time, is off and starts a refresh`() {
        store(AlertCounts(emptyMap()), age = Duration.ofHours(1))

        service.onStartListening()

        assertEquals("Old, 1:05\u202fPM: 0 firing", tile.subtitle)
        assertEquals(Tile.STATE_INACTIVE, tile.state)
        assertEquals(1, graph.surfaceWork().refreshes)
    }

    @Test
    fun `follows a new value only while the panel is open`() {
        service.onStartListening()
        assertEquals("No value yet", tile.subtitle)

        store(firing)
        assertEquals("3 firing", tile.subtitle)

        service.onStopListening()
        store(AlertCounts(emptyMap()))
        assertEquals("3 firing", tile.subtitle)
    }

    @Test
    fun `a tap opens the alerts of the active profile`() {
        runBlocking { graph.profiles.activate(OFFICE.id) }

        assertEquals(SurfaceDestination.Alerts(OFFICE.id), openedByTap().surfaceDestination())
    }

    @Test
    fun `a tap without a profile opens the app`() {
        runBlocking { listOf(HOME.id, OFFICE.id).forEach { graph.profiles.delete(it) } }

        val opened = openedByTap()

        assertEquals(null, opened.surfaceDestination())
        assertEquals(Intent.ACTION_MAIN, opened.action)
        service.onStartListening()
        assertEquals("No profile", tile.subtitle)
    }

    @Test
    fun `the app reads counts for the tile only while it exists`() {
        service.onTileAdded()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(stored.hasTile)

        service.onTileRemoved()
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(stored.hasTile)
    }

    private fun openedByTap(): Intent {
        service.onClick()
        shadowOf(Looper.getMainLooper()).idle()
        return shadowOf(application).nextStartedActivity
    }

    private fun store(
        counts: AlertCounts,
        age: Duration = Duration.ZERO,
        profile: ProfileId = HOME.id,
    ) {
        runBlocking { graph.surfaceStore().update { it.copy(alerts = mapOf(profile to readBefore(counts, age))) } }
        shadowOf(Looper.getMainLooper()).idle()
    }
}
