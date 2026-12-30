package org.dr460nf1r3.dragoneye.wear.tile

import android.app.Activity
import android.graphics.Color
import android.widget.FrameLayout
import androidx.wear.tiles.renderer.TileRenderer
import com.google.common.util.concurrent.Futures
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.TimeZoneOfTheImages
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_LARGE
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_SMALL
import org.dr460nf1r3.dragoneye.testing.screens.watchPicture
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val LARGEST = 1.24f

/** Draws the tile with the renderer of the Tiles library, which gives views like the system of the watch. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlertsTileScreenshotTest {
    @get:Rule
    val zone = TimeZoneOfTheImages()

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `small display`() = picture("AlertsTile_small", COUNTS)

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `large display`() = picture("AlertsTile_large", TWO)

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `german with the largest font`() = picture("AlertsTile_german", COUNTS)

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `no alert`() = picture("AlertsTile_empty", NOTHING)

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `app lock on`() = picture("AlertsTile_locked", watchAlerts(alerts = null, FEW).glance())

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `old counts`() = picture("AlertsTile_old", watchAlerts(alerts = null, FEW).glance(LATER))

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `old counts in german with the largest font`() =
        picture("AlertsTile_old_german", watchAlerts(alerts = null).glance(LATER))

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `no alert, but old`() =
        picture("AlertsTile_old_empty", watchAlerts(emptyList(), counts = emptyMap()).glance(LATER))

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `alerts that nobody read in german with the largest font`() =
        picture("AlertsTile_not_read_german", glanceOf(WatchState.NotRead(alerts = null, problem = null)))

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `current counts next to a profile without data in german with the largest font`() =
        picture("AlertsTile_part_german", PART)

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `nothing from the phone`() = picture("AlertsTile_missing", glanceOf(WatchState.Missing))

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `message in german with the largest font`() =
        picture("AlertsTile_update_german", glanceOf(WatchState.UpdatePhone))

    private fun picture(
        name: String,
        glance: Glance,
    ) {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val parent = FrameLayout(activity).apply { setBackgroundColor(Color.BLACK) }
        activity.setContentView(parent)
        val (tile, resources) = activity.tileFor(glance)
        val layout = checkNotNull(tile.entries().first().layout)
        val renderer = TileRenderer(activity, activity.mainExecutor) {}
        val inflated = renderer.inflateAsync(layout, resources.collectResources(), parent)
        shadowOf(activity.mainLooper).idle()
        assertEquals(parent.getChildAt(0), Futures.getDone(inflated))
        shadowOf(activity.mainLooper).idle()
        watchPicture(name, parent)
    }

    private companion object {
        val FEW = mapOf(AlertSeverity.CRITICAL to 2, AlertSeverity.WARNING to 12)
        val TWO = watchAlerts(listOf(SAMPLE_WATCH_ALERT), FEW).glance()
    }
}
