package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.FEW_BUCKETS
import org.dr460nf1r3.dragoneye.core.chart.HEATMAP_SCENES
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.ShownChart
import org.dr460nf1r3.dragoneye.core.chart.rows
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class HeatmapPanelTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `says the range of the buckets and where most values are`() {
        show(FEW_BUCKETS)

        assertSays("Latency. Heatmap, 2 buckets from 0 s to 2 s. Most values in 1 s – 2 s, 2026-03-10 12:00:00")
    }

    @Test
    fun `without data it says so`() {
        show(FEW_BUCKETS.copy(data = sampleData()))

        assertSays("Latency. No data")
    }

    @Test
    fun `empty buckets are not a panel without data`() {
        show(ALL_ZERO)

        assertSays("All buckets are empty")
        compose.onNodeWithText("All buckets are empty", substring = true, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `the full screen says that all buckets are empty, and can still be zoomed`() {
        val shown = ShownChart(compose, ALL_ZERO)
        compose.onNodeWithText("All buckets are empty", substring = true).assertIsDisplayed()

        shown.perform("Zoom in")
        assertNotEquals(SAMPLE_RANGE, shown.viewport)
    }

    @Test
    fun `too many columns are a reason and not an empty panel`() {
        show(FEW_BUCKETS.copy(data = sampleData(sampleSeries("1", List(2_001) { 1.0 }))))

        assertSays("Too many buckets to show")
    }

    @Test
    fun `of several histograms it names the ones that it does not show`() {
        show(HEATMAP_SCENES.getValue("heatmap_several"))

        assertSays("Shows the first of 2 histograms")
    }

    @Test
    fun `the full screen also names the histograms that it does not show`() {
        ShownChart(compose, HEATMAP_SCENES.getValue("heatmap_several"))

        compose.onNodeWithText("Shows the first of 2 histograms, as Grafana does").assertIsDisplayed()
    }

    @Test
    fun `without a touch the chart shows the fullest bucket of the last column`() {
        ShownChart(compose, WITHOUT_LEGEND)

        assertRead(bucket = "1 s – 2 s", count = "40")
    }

    @Test
    fun `a tap selects the cell under the finger, and a step the fullest one of the next column`() {
        val shown = ShownChart(compose, WITHOUT_LEGEND)
        shown.node.performTouchInput { click(Offset(x = width * 0.7f, y = height * 0.2f)) }
        assertRead(bucket = "1 s – 2 s", count = "5")

        shown.node.performTouchInput { click(Offset(x = width * 0.7f, y = height * 0.7f)) }
        assertRead(bucket = "0 s – 1 s", count = "8")

        shown.perform("Next value")
        assertRead(bucket = "1 s – 2 s", count = "40")
    }

    @Test
    fun `a tap selects the cell of the lowest count`() {
        val shown = ShownChart(compose, WITHOUT_LEGEND)
        shown.node.performTouchInput { click(Offset(x = width * 0.2f, y = height * 0.7f)) }

        assertRead(bucket = "0 s – 1 s", count = "1")
    }

    @Test
    fun `a zoom changes the time of the panel`() {
        val shown = ShownChart(compose, WITHOUT_LEGEND)
        shown.perform("Zoom in")

        assertNotEquals(SAMPLE_RANGE, shown.viewport)
    }

    private fun assertRead(
        bucket: String,
        count: String,
    ) {
        compose.onNodeWithText(bucket).assertIsDisplayed()
        compose.onNodeWithText(count).assertIsDisplayed()
    }

    private fun assertSays(text: String) =
        compose.onNodeWithContentDescription(text, substring = true).assertIsDisplayed()

    private fun show(scene: PanelScene) =
        compose.setContent {
            Themed {
                Box(Modifier.size(width = 340.dp, height = 220.dp)) {
                    PanelChart(panel = scene.panel, data = scene.data, range = SAMPLE_RANGE, zone = ZoneOffset.UTC)
                }
            }
        }
}

private val ALL_ZERO = FEW_BUCKETS.copy(data = sampleData(rows("1" to listOf(0.0, 0.0))))

// The legend also has the highest count.
private val WITHOUT_LEGEND =
    FEW_BUCKETS.run {
        copy(panel = panel.copy(content = (panel.content as HeatmapContent).copy(hasLegend = false)))
    }
