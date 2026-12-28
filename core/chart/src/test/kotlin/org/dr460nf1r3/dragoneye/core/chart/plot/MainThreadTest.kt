package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.chart.data.Candlestick
import org.dr460nf1r3.dragoneye.core.chart.data.DERIVED_NAMES
import org.dr460nf1r3.dragoneye.core.chart.data.XyChart
import org.dr460nf1r3.dragoneye.core.chart.data.candlestickOf
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.xyChartOf
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.awaitCalculation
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
        val points = MainThreadReads(single.points)
        val watched = XyChart(listOf(single.copy(points = points)), chart.axis)
        points.reset()

        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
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
        val candles = MainThreadReads(chart.candles)
        val watched = Candlestick(fields = chart.fields, candles = candles, model = chart.model, step = chart.step)
        candles.reset()

        compose.setContent { Themed { Text(candleSentences(watched, ENGLISH_UTC).first()) } }

        compose.onNodeWithText("5000 candles").assertIsDisplayed()
        assertTrue("${candles.mainReads} reads", candles.mainReads <= 1)
    }

    @Test
    fun `a legend has its calculated values from another thread`() {
        val rows = priceRows(ROWS)
        val columns = rows.fields.map { field -> (field.column as? Column.Numbers)?.let { MainThreadReads(it.values) } }
        val watched =
            rows.fields.zip(columns) { field, reads ->
                if (reads == null) field else field.copy(column = Column.Numbers(reads))
            }
        val legend = LegendOptions(isVisible = true, isTable = true, listOf(Calculation.Standard.COUNT))
        val scene = prices(listOf(rows.copy(fields = watched)), CandlestickContent(legend, isShowingAllFields = true))

        compose.setContent { DragonEyeTheme(isMotionRemoved = true) { SmallChart(scene) } }

        compose.awaitCalculation()
        assertEquals(0, columns.sumOf { it?.mainReads ?: 0 })
    }
}
