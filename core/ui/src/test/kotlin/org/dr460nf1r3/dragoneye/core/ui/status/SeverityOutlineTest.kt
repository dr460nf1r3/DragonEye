package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toPixelMap
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.shape
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

// A mark of 10 dp on a screen with 320 dpi.
private const val SMALL_PIXELS = 20
private const val LARGE_PIXELS = 240

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SeverityOutlineTest {
    @Test
    fun `a small mark tells its meaning without its colour`() {
        val coverage = Severity.entries.associateWith { it.coverage(SMALL_PIXELS) }

        coverage.forEach { (first, pixels) ->
            coverage.filterKeys { it > first }.forEach { (second, others) ->
                val difference = pixels.differenceTo(others)
                assertTrue("$first and $second differ in $difference of the area", difference >= 0.1f)
            }
        }
    }

    /** The watch cannot have the library with the shapes, so it shows drawables of them. */
    @Test
    fun `the drawable for the watch has the outline of the phone`() {
        val context = RuntimeEnvironment.getApplication()

        Severity.entries.forEach { severity ->
            val drawable = checkNotNull(context.getDrawable(severity.shape))
            drawable.setBounds(0, 0, LARGE_PIXELS, LARGE_PIXELS)
            val watch = coveredParts(LARGE_PIXELS) { drawable.draw(it.nativeCanvas) }

            val difference = severity.coverage(LARGE_PIXELS).differenceTo(watch)
            assertTrue("$severity differs in $difference of the area", difference <= 0.001f)
        }
    }

    private fun List<Float>.differenceTo(others: List<Float>): Float =
        zip(others) { left, right -> abs(left - right) }.sum() / size

    private fun Severity.coverage(pixels: Int): List<Float> {
        val size = Size(width = pixels.toFloat(), height = pixels.toFloat())
        return coveredParts(pixels) { it.drawPath(outline(size), Paint()) }
    }

    private fun coveredParts(
        pixels: Int,
        drawing: (Canvas) -> Unit,
    ): List<Float> {
        val image = ImageBitmap(width = pixels, height = pixels)
        drawing(Canvas(image))
        val map = image.toPixelMap()
        return List(pixels * pixels) { map[it % pixels, it / pixels].alpha }
    }
}
