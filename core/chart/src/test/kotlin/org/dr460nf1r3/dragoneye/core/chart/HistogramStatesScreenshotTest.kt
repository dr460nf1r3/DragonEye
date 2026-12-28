package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a histogram shows without enough data, with too much of it, and with large text. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w480dp-h900dp-notnight")
class HistogramStatesScreenshotTest {
    private val full = HISTOGRAM_SCENES.getValue("histogram")

    @Test
    fun oneValue() = capture("one_value", sampleData(sampleSeries("shop", listOf(12.0))))

    @Test
    @Config(fontScale = 2f)
    fun largeText() = capturePanel("histogram_large_text", full.panel, full.data)

    @Test
    fun empty() = capture("empty", sampleData())

    @Test
    @Config(qualifiers = "de-w480dp-h900dp-notnight")
    fun tooManyBucketsInGerman() =
        capture("too_many_german", sampleData(sampleSeries("shop", List(2_001) { it * 20.0 })))

    @Test
    fun oneQueryFailed() =
        capture("error", FEW_VALUES.data.copy(errors = mapOf("B" to "parse error: unexpected end of input")))

    private fun capture(
        name: String,
        data: PanelData,
    ) = capturePanel("histogram_$name", FEW_VALUES.panel, data)
}
