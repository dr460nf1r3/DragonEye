package org.dr460nf1r3.dragoneye.core.diagram.plane

import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColors
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.coroutines.CoroutineContext

/** One dp is one pixel here, and one unit of the plane at the start. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PlaneImageTest {
    @get:Rule
    val compose = createComposeRule()

    private val waiting = ArrayDeque<Runnable>()
    private val places = mutableListOf<PlanePlace>()
    private val state = PlaneState()

    @Test
    fun `the last image moves with a pan, and only the last place gets the next one`() {
        show()
        calculate()
        assertEquals(Color.Red, colorAt(100f))

        repeat(5) {
            compose.runOnIdle { state.transform(focus = Offset.Zero, distance = Offset(x = 10f, y = 0f), zoom = 1f) }
        }

        assertEquals(1, places.size)
        assertEquals(Color.White, colorAt(100f))
        assertEquals(Color.Red, colorAt(150f))
        calculate()
        calculate()
        assertEquals(state.place, places.last())
        assertEquals("${places.size} images for 5 frames", 3, places.size)
    }

    private fun show() {
        val scene = ImageScene(places)
        compose.setContent {
            Themed {
                DiagramPlane(
                    scene = scene,
                    state = state.apply { show(scene, Density(1f)) },
                    modifier = Modifier.size(200.dp).background(Color.White),
                    threads = CalculationThreads(Later(waiting)),
                )
            }
        }
        compose.waitForIdle()
    }

    private fun calculate() {
        Thread { waiting.removeFirst().run() }.apply { start() }.join()
        compose.waitForIdle()
    }

    private fun colorAt(x: Float) =
        compose
            .onRoot()
            .captureToImage()
            .toPixelMap()[x.toInt(), 100]

    private class Later(
        private val waiting: ArrayDeque<Runnable>,
    ) : CoroutineDispatcher() {
        override fun dispatch(
            context: CoroutineContext,
            block: Runnable,
        ) {
            waiting += block
        }
    }

    // A red square in the middle of the plane.
    private class ImageScene(
        private val places: MutableList<PlanePlace>,
    ) : DiagramScene {
        override val bounds = Rect(Offset.Zero, Size(width = 400f, height = 400f))
        override val scales = PlaneScales(largestFit = 1f, largest = 8f)
        override val items = emptyList<PlaneItem>()
        override val byId = emptyMap<String, PlaneItem>()
        override val start = PlaneStart(Rect(left = 100f, top = 100f, right = 300f, bottom = 300f), largest = 1f)
        override val hasImages = true

        override fun imagesAt(
            place: PlanePlace,
            colors: MarkColors,
        ): List<PlaneImage> {
            assertFalse(Looper.getMainLooper().isCurrentThread)
            places += place
            val image = ImageBitmap(width = 1, height = 1)
            Canvas(image)
                .drawRect(Rect(Offset.Zero, Size(width = 1f, height = 1f)), Paint().apply { color = Color.Red })
            return listOf(PlaneImage(Rect(center = Offset(x = 200f, y = 200f), radius = 10f), image))
        }

        override fun DrawScope.draw(
            place: PlanePlace,
            selected: String?,
            pen: PlanePen,
        ) = pen.images.forEach { with(it) { draw(place) } }
    }
}
