package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

private const val PIXELS = 20

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SeverityOutlineTest {
    @Test
    fun `a small mark tells its meaning without its colour`() {
        val coverage = Severity.entries.associateWith { it.coverage() }

        coverage.forEach { (first, pixels) ->
            coverage.filterKeys { it > first }.forEach { (second, others) ->
                val difference = pixels.zip(others) { left, right -> abs(left - right) }.sum() / pixels.size
                assertTrue("$first and $second differ in $difference of the area", difference >= 0.1f)
            }
        }
    }

    // The part of each pixel that a mark of 10 dp covers on a screen with 320 dpi.
    private fun Severity.coverage(): List<Float> {
        val image = ImageBitmap(width = PIXELS, height = PIXELS)
        val size = Size(width = PIXELS.toFloat(), height = PIXELS.toFloat())
        Canvas(image).drawPath(outline(size), Paint())
        val map = image.toPixelMap()
        return List(PIXELS * PIXELS) { map[it % PIXELS, it / PIXELS].alpha }
    }
}
