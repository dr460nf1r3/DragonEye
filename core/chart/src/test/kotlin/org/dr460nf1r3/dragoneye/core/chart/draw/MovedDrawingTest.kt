package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val PLOT = "plot"
private const val WIDTH = 10f

/** The plot is from 20 to 120 on both axes, and shows the numbers from 0 to 100. The mark is at 40 to 50. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MovedDrawingTest {
    @get:Rule
    val compose = createComposeRule()

    private val frame =
        PlotFrame(Rect(offset = Offset(x = 20f, y = 0f), size = Size(width = 100f, height = 100f)), 0L..100)
    private var window by mutableStateOf(0L..100)

    @Test
    fun `an old drawing is where its data are in the new window`() {
        show()
        assertEquals(60..69, marked(y = 50))

        window = 30L..130
        assertEquals(30..39, marked(y = 50))

        window = 20L..70
        assertEquals(60..79, marked(y = 50))

        window = -100L..100
        assertEquals(90..94, marked(y = 50))
    }

    @Test
    fun `an old drawing stays between the sides of the plot, and its labels do not`() {
        show()

        window = 45L..145

        assertEquals(20..24, marked(y = 50))
        assertEquals(15..24, marked(y = 110))
    }

    private fun show() =
        compose.setContent {
            Canvas(Modifier.testTag(PLOT).size(140.dp).movedTo(window, frame)) {
                drawRect(Color.Red, Offset(x = frame.xOf(40), y = 0f), Size(width = WIDTH, height = size.height))
            }
        }

    private fun marked(y: Int): IntRange {
        val pixels = compose.onNodeWithTag(PLOT).captureToImage().toPixelMap()
        val red = (0 until pixels.width).filter { pixels[it, y] == Color.Red }
        return red.first()..red.last()
    }
}
