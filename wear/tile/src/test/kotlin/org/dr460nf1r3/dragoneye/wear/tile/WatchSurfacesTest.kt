package org.dr460nf1r3.dragoneye.wear.tile

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.test.core.app.ApplicationProvider
import androidx.wear.protolayout.ActionBuilders.launchAction
import androidx.wear.protolayout.testing.LayoutElementAssertionsProvider
import androidx.wear.protolayout.testing.hasClickable
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

private const val TILE = "androidx.wear.tiles.action.REQUEST_TILE_UPDATE"
private const val COMPLICATION = "android.support.wearable.complications.ACTION_REQUEST_UPDATE_ALL"

@RunWith(RobolectricTestRunner::class)
class WatchSurfacesTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `an update asks the system for the tile and the complication`() {
        WatchSurfaces(app).update()
        shadowOf(app.mainLooper).idle()

        val requests = shadowOf(app).broadcastIntents.map { it.action }
        assertEquals(setOf(TILE, COMPLICATION), requests.toSet())
    }

    @Test
    fun `a tap on the tile or the complication opens the app`() {
        val activity = ComponentName(app, "Launcher")
        val packages = shadowOf(app.packageManager)
        val _ = packages.addActivityIfNotPresent(activity)
        val launcher = IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        packages.addIntentFilterForActivity(activity, launcher)

        val entries = app.tileFor(COUNTS).first.entries()
        val taps = TYPES.map { checkNotNull(alertsComplication(app, it, COUNTS)).defaultComplicationData.tapAction }

        assertEquals(2, entries.size)
        entries.forEach { entry ->
            LayoutElementAssertionsProvider(entry.root())
                .onElement(hasClickable(launchAction(activity)))
                .assertExists()
        }
        taps.forEach { tap -> assertEquals(activity, shadowOf(tap).savedIntent.component) }
    }
}
