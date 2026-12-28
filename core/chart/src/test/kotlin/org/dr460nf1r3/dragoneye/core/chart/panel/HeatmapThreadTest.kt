package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.test.StandardTestDispatcher
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapModel
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.heatmapOf
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.rows
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The other thread only works when the test wants it, so work of the main thread is visible before that. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h700dp")
class HeatmapThreadTest {
    @get:Rule
    val compose = createComposeRule()

    private val otherThread = StandardTestDispatcher()
    private var model by mutableStateOf(modelOf("1" to listOf(1.0, 0.0, 8.0, 3.0), "2" to listOf(4.0, 2.0, 5.0, 40.0)))

    @Test
    fun `the main thread does not fill the image of the cells`() {
        show()
        compose.onNodeWithContentDescription(CALCULATING).assertExists()
        val empty = cellColor()

        finishImage()

        compose.onNodeWithContentDescription(CALCULATING).assertDoesNotExist()
        assertNotEquals(empty, cellColor())
    }

    @Test
    fun `the image before stays until the next one is ready`() {
        show()
        finishImage()
        val before = cellColor()

        model = modelOf("1" to listOf(9.0, 9.0, 9.0, 40.0), "2" to listOf(1.0, 1.0, 1.0, 1.0))
        compose.waitForIdle()
        compose.onNodeWithContentDescription(CALCULATING).assertDoesNotExist()
        assertEquals(before, cellColor())

        finishImage()
        assertNotEquals(before, cellColor())
    }

    private fun finishImage() {
        otherThread.scheduler.advanceUntilIdle()
        compose.waitForIdle()
    }

    // A place in the upper bucket of the last column, which has the most values.
    private fun cellColor(): Color {
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        return pixels[pixels.width * 9 / 10, pixels.height / 5]
    }

    private fun show() =
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                HeatmapPlot(
                    model = model,
                    content = HeatmapContent(),
                    palette = PALETTE,
                    window = model.columns.run { first().time.first..last().time.last },
                    labels = TimePlaceLabels(ENGLISH_UTC),
                    modifier = Modifier.size(width = 340.dp, height = 400.dp),
                    otherThread = otherThread,
                )
            }
        }

    private companion object {
        const val CALCULATING = "Calculating the chart"
        val PALETTE = StableList(listOf(Color.Blue, Color.Red))

        fun modelOf(vararg buckets: Pair<String, List<Double>>): HeatmapModel {
            val fields = fieldsOf(rows(*buckets))
            val result = heatmapOf(fields = fields, content = HeatmapContent(), window = null, region = ENGLISH_UTC)
            return checkNotNull(result.model)
        }
    }
}
