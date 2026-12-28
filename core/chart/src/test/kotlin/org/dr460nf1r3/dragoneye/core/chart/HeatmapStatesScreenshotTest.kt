package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Heatmaps with few cells, with none or too many of them, and with an error. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w480dp-h900dp-notnight")
class HeatmapStatesScreenshotTest {
    private val full = HEATMAP_SCENES.getValue("heatmap")

    @Test
    @Config(fontScale = 2f)
    fun largeText() = capture("large_text", full.data)

    @Test
    fun oneColumn() = capture("one_column", sampleData(rows("0.1" to listOf(3.0), "0.5" to listOf(8.0))))

    @Test
    fun empty() = capture("empty", sampleData())

    @Test
    fun emptyBuckets() = capture("zero", sampleData(rows("0.1" to listOf(0.0, 0.0), "0.5" to listOf(0.0, 0.0))))

    @Test
    @Config(qualifiers = "de-w480dp-h900dp-notnight")
    fun tooManyColumnsInGerman() = capture("too_many_german", sampleData(sampleSeries("0.1", List(2_001) { 1.0 })))

    @Test
    fun oneQueryFailed() =
        capture("error", full.data.copy(errors = mapOf("B" to "parse error: unexpected end of input")))

    private fun capture(
        name: String,
        data: PanelData,
    ) = capturePanel("heatmap_$name", full.copy(data = data))
}
