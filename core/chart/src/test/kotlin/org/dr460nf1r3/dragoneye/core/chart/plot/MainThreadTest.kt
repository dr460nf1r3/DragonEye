package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.chart.data.Candlestick
import org.dr460nf1r3.dragoneye.core.chart.data.DERIVED_NAMES
import org.dr460nf1r3.dragoneye.core.chart.data.XyChart
import org.dr460nf1r3.dragoneye.core.chart.data.candlestickOf
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.xyChartOf
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.panel.SeriesLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val ROWS = 5_000

/** With many values, the main thread only reads finished results. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class MainThreadTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `an XY chart has its marks from another thread`() {
        val content = XyChartContent(SAMPLE_LEGEND)
        val fields = fieldsOf(*manyPoints(ROWS).data.frames.toTypedArray())
        val chart = checkNotNull(xyChartOf(fields, content, ENGLISH_UTC))
        val single = chart.series.single()
        val points = WatchedList(single.points)
        val watched = XyChart(listOf(single.copy(points = points)), chart.axis)
        points.reset()

        compose.setContent {
            Themed {
                Column {
                    XyPlot(watched, watched.axis.window)
                    Text(watched.legendItems().joinToString { it.name })
                }
            }
        }

        compose.awaitCalculation()
        assertEquals(0, points.mainReads)
    }

    @Test
    fun `the description of candles reads only the last one`() {
        val fields = fieldsOf(priceRows(ROWS))
        val chart =
            checkNotNull(candlestickOf(fields, CandlestickContent(SAMPLE_LEGEND), DERIVED_NAMES))
        val candles = WatchedList(chart.candles)
        val watched = Candlestick(fields = chart.fields, candles = candles, model = chart.model, step = chart.step)
        candles.reset()

        compose.setContent { Themed { Text(candleSentences(watched, ENGLISH_UTC).first()) } }

        compose.onNodeWithText("5000 candles").assertIsDisplayed()
        assertTrue("${candles.mainReads} reads", candles.mainReads <= 1)
    }

    @Test
    fun `a legend has its calculated values from another thread`() {
        val fields = fieldsOf(priceRows(ROWS))
        val content = CandlestickContent(SAMPLE_LEGEND, isShowingAllFields = true)
        val line = checkNotNull(candlestickOf(fields, content, DERIVED_NAMES)).lines.single()
        val samples = WatchedList(line.samples)
        val legend = LegendOptions(isVisible = true, isTable = true, listOf(Calculation.Standard.COUNT))

        compose.setContent { Themed { SeriesLegend(StableList(listOf(line.copy(samples = samples))), legend) } }

        compose.onNodeWithText("average").assertIsDisplayed()
        compose.waitFor("The legend has no number") {
            compose.onAllNodesWithText("5000").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(0, samples.mainReads)
    }
}
