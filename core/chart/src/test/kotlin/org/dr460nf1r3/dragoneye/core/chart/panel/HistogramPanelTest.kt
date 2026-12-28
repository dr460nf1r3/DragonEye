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
import org.dr460nf1r3.dragoneye.core.chart.FEW_VALUES
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.ShownChart
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class HistogramPanelTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `says the total, the range and the fullest bucket of a series`() {
        show(FEW_VALUES.data)

        val text = "Latency. shop: 4 values from 0 ms to 40 ms. The fullest bucket goes from 0 ms to 10 ms and has 2"
        compose.onNodeWithContentDescription(text).assertIsDisplayed()
    }

    @Test
    fun `without data it says so`() {
        show(sampleData())

        compose.onNodeWithContentDescription("Latency. No data").assertIsDisplayed()
    }

    @Test
    fun `too many buckets are a reason and not an empty panel`() {
        show(
            data = sampleData(sampleSeries("shop", List(2_001) { it * 2.0 })),
            content = HistogramContent(SAMPLE_LEGEND, bucketSize = 1.0),
        )

        compose.onNodeWithContentDescription("Too many buckets to show", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a tap shows the limits and the count of the bucket`() {
        val shown = ShownChart(compose, FEW_VALUES)
        compose.onNodeWithText("No value selected").assertIsDisplayed()

        shown.node.performTouchInput { click(Offset(x = width * 0.4f, y = centerY)) }

        compose.onNodeWithText("10 ms – 20 ms").assertIsDisplayed()
        compose.onNodeWithText("1").assertIsDisplayed()
    }

    @Test
    fun `a zoom and a move change the visible buckets and not the time`() {
        val shown = ShownChart(compose, FEW_VALUES)
        shown.perform("Zoom in")
        shown.perform("Move right")
        assertEquals(SAMPLE_RANGE, shown.viewport)

        shown.node.performTouchInput { click(Offset(x = width * 0.9f, y = centerY)) }
        compose.onNodeWithText("30 ms – 40 ms").assertIsDisplayed()

        shown.node.performTouchInput { click(Offset(x = width * 0.3f, y = centerY)) }
        compose.onNodeWithText("–").assertIsDisplayed()
    }

    private fun show(
        data: PanelData,
        content: HistogramContent = FEW_VALUES.panel.content as HistogramContent,
    ) = compose.setContent {
        DragonEyeTheme(isMotionRemoved = true) {
            Box(Modifier.size(width = 340.dp, height = 220.dp)) {
                PanelChart(
                    panel = samplePanel(content, FEW_VALUES.panel.fields.defaults, title = "Latency"),
                    data = data,
                    range = SAMPLE_RANGE,
                    zone = ZoneOffset.UTC,
                )
            }
        }
    }
}
