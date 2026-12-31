package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.CHECKS
import org.dr460nf1r3.dragoneye.core.chart.HISTORY
import org.dr460nf1r3.dragoneye.core.chart.OUTAGE_HISTORY
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.ShownChart
import org.dr460nf1r3.dragoneye.core.chart.data.NO_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.chart.plot.PlotInput
import org.dr460nf1r3.dragoneye.core.chart.plot.StatusHistoryDrawing
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.chart.sample.wave
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.ui.share.Picture
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.waitForDrawn
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import java.time.ZoneOffset

// A sample has 2 dp, and a picture has 2.5 pixels for each dp.
private const val PIXELS_OF_A_SAMPLE = 5

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class StatusHistoryPanelTest {
    @get:Rule
    val compose = createComposeRule()

    private val history = StatusHistoryContent(SAMPLE_LEGEND)

    @Test
    fun `says its states with the times of the samples`() {
        show(OUTAGE_HISTORY.panel, OUTAGE_HISTORY.data)

        compose
            .onNodeWithContentDescription("Checks. backup: Up since 11:00. Before: Down from 10:00, Up from 09:00")
            .assertIsDisplayed()
    }

    @Test
    fun `without data it says so`() {
        show(samplePanel(history, title = "Checks"), sampleData())

        compose.onNodeWithContentDescription("Checks. No data").assertIsDisplayed()
    }

    @Test
    fun `more samples than space are not a chart`() {
        val fields = fieldsOf(sampleSeries("up", wave(middle = 1.0, height = 0.0)))
        compose.setContent {
            Themed {
                StatusHistoryDrawing(history).Small(
                    PlotInput(StableList(fields), SAMPLE_RANGE.toWindow(), ENGLISH_UTC),
                    Modifier.size(width = 340.dp, height = 220.dp),
                )
            }
        }

        compose
            .onNodeWithText("Too many samples to show. The query returned 180 samples", substring = true)
            .assertIsDisplayed()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `a picture for another app gets the width that all samples need`() {
        val samples = 700
        val fields = fieldsOf(sampleSeries(name = "up", values = List(samples) { 1.0 }, step = Duration.ofSeconds(10)))
        var picture: ImageBitmap? = null
        compose.setContent {
            Themed {
                Picture(onTake = { picture = it }, header = {}) {
                    StatusHistoryDrawing(history).Small(
                        PlotInput(StableList(fields), SAMPLE_RANGE.toWindow(), ENGLISH_UTC),
                        Modifier.fillMaxWidth().height(220.dp),
                    )
                }
            }
        }

        compose.waitForDrawn("There is no picture") { picture != null }

        assertTrue(checkNotNull(picture).width >= samples * PIXELS_OF_A_SAMPLE)
    }

    @Test
    fun `the full screen says what the colours mean, also if the dashboard hides the legend`() {
        val hidden = CHECKS.run { copy(panel = panel.copy(content = HISTORY.copy(legend = NO_LEGEND))) }

        ShownChart(compose, hidden)

        listOf("Up", "Slow", "Down").forEach { state ->
            assertTrue(state, compose.onAllNodesWithText(state).fetchSemanticsNodes().isNotEmpty())
        }
    }

    private fun show(
        panel: Panel,
        data: PanelData,
    ) = compose.setContent {
        Themed {
            Box(Modifier.size(width = 340.dp, height = 220.dp)) {
                PanelChart(panel = panel, data = data, range = SAMPLE_RANGE, zone = ZoneOffset.UTC)
            }
        }
    }
}
