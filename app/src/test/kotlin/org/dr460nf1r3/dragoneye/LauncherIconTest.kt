package org.dr460nf1r3.dragoneye

import android.graphics.drawable.AdaptiveIconDrawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.xmlpull.v1.XmlPullParser

private const val ANDROID = "http://schemas.android.com/apk/res/android"

@RunWith(RobolectricTestRunner::class)
class LauncherIconTest {
    private val resources = RuntimeEnvironment.getApplication().resources

    /** A themed icon has one colour, so the coloured layer would lose the pupil and the iris. */
    @Test
    fun `the themed icon has a layer of its own`() {
        val layers = mutableMapOf<String, Int>()
        resources.getXml(R.mipmap.ic_launcher).use { icon ->
            while (icon.next() != XmlPullParser.END_DOCUMENT) {
                if (icon.eventType == XmlPullParser.START_TAG && icon.name != "adaptive-icon") {
                    layers[icon.name] = icon.getAttributeResourceValue(ANDROID, "drawable", 0)
                }
            }
        }

        assertEquals(
            mapOf(
                "background" to R.drawable.ic_launcher_background,
                "foreground" to R.drawable.ic_launcher_foreground,
                "monochrome" to R.drawable.ic_launcher_monochrome,
            ),
            layers,
        )
    }

    /**
     * The F-Droid repository needs a PNG file, because its tools cannot draw the layers. It has no mask, because each
     * client cuts the corners in its own way.
     */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w512dp-h512dp-mdpi")
    fun `the icon of the F-Droid repository`() {
        val icon = resources.getDrawable(R.mipmap.ic_launcher, null) as AdaptiveIconDrawable
        captureRoboImage("src/test/screenshots/LauncherIcon.png") {
            Canvas(Modifier.fillMaxSize()) { drawVisiblePartOf(icon) }
        }
    }

    private fun DrawScope.drawVisiblePartOf(icon: AdaptiveIconDrawable) {
        val hiddenEdge = (size.width * AdaptiveIconDrawable.getExtraInsetFraction()).toInt()
        val end = size.width.toInt() + hiddenEdge
        drawIntoCanvas { canvas ->
            listOf(icon.background, icon.foreground).forEach { layer ->
                layer.setBounds(-hiddenEdge, -hiddenEdge, end, end)
                layer.draw(canvas.nativeCanvas)
            }
        }
    }
}
