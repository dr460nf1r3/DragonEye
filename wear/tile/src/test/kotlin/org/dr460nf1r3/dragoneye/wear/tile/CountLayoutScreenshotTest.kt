package org.dr460nf1r3.dragoneye.wear.tile

import android.app.Activity
import android.graphics.Color
import android.widget.FrameLayout
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.DeviceParametersBuilders.SCREEN_SHAPE_ROUND
import androidx.wear.protolayout.LayoutElementBuilders.Layout
import androidx.wear.protolayout.ResourceBuilders.Resources
import androidx.wear.protolayout.expression.VersionBuilders.VersionInfo
import androidx.wear.tiles.renderer.TileRenderer
import com.google.common.util.concurrent.Futures
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_LARGE
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_SMALL
import org.dr460nf1r3.dragoneye.testing.screens.watchPicture
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws the layout with the renderer of the Tiles library, which gives views like the system of the watch. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CountLayoutScreenshotTest {
    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `small display`() = watchPicture("CountLayout_small", tileOnBlack(firing = 7))

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `large display`() = watchPicture("CountLayout_large", tileOnBlack(firing = 128))

    private fun tileOnBlack(firing: Int): FrameLayout {
        val parent = FrameLayout(activity).apply { setBackgroundColor(Color.BLACK) }
        activity.setContentView(parent)
        val layout = Layout.fromLayoutElement(countLayout(activity, parametersWithFontScale(), firing))
        val renderer = TileRenderer(activity, activity.mainExecutor) {}
        val inflated = renderer.inflateAsync(layout, Resources.Builder().setVersion("1").build(), parent)
        shadowOf(activity.mainLooper).idle()
        assertEquals(parent.getChildAt(0), Futures.getDone(inflated))
        shadowOf(activity.mainLooper).idle()
        return parent
    }

    private fun parametersWithFontScale(): DeviceParameters {
        val metrics = activity.resources.displayMetrics
        return DeviceParameters
            .Builder()
            .setScreenWidthDp((metrics.widthPixels / metrics.density).toInt())
            .setScreenHeightDp((metrics.heightPixels / metrics.density).toInt())
            .setScreenDensity(metrics.density)
            .setScreenShape(SCREEN_SHAPE_ROUND)
            .setFontScale(activity.resources.configuration.fontScale)
            .setRendererSchemaVersion(VersionInfo.CURRENT)
            .build()
    }
}
