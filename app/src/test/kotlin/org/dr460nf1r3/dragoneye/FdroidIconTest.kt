package org.dr460nf1r3.dragoneye

import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.dr460nf1r3.dragoneye.core.look.R as Look

@RunWith(RobolectricTestRunner::class)
class FdroidIconTest {
    /**
     * The F-Droid repository needs a PNG file, because its tools cannot draw the layers. It has no mask, because each
     * client cuts the corners in its own way.
     */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w512dp-h512dp-mdpi")
    fun `the icon of the F-Droid repository`() {
        val resources = RuntimeEnvironment.getApplication().resources
        val icon = resources.getDrawable(Look.mipmap.ic_launcher, null) as AdaptiveIconDrawable
        val layers = listOf(icon.background, icon.foreground)
        picture("LauncherIcon") {
            Canvas(Modifier.fillMaxSize()) { drawVisiblePartOf(layers) }
        }
    }

    private fun DrawScope.drawVisiblePartOf(layers: List<Drawable>) {
        val hiddenEdge = (size.width * AdaptiveIconDrawable.getExtraInsetFraction()).toInt()
        val end = size.width.toInt() + hiddenEdge
        drawIntoCanvas { canvas ->
            layers.forEach { layer ->
                layer.setBounds(-hiddenEdge, -hiddenEdge, end, end)
                layer.draw(canvas.nativeCanvas)
            }
        }
    }
}
