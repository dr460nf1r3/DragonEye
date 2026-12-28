package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.chart.data.NO_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.histogramOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.math.LinearScale
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.junit.Assert.assertEquals
import org.junit.Test

/** Four buckets of 100 pixels, and the third one is empty. */
class BucketBarsTest {
    private val content = HistogramContent(NO_LEGEND, bucketSize = 10.0)
    private val series = seriesOf("web", listOf(1.0, 2.0, 15.0, 35.0))
    private val model = histogramOf(fieldsOf(series, panel = panelOf(content)), content, ENGLISH_UTC).model!!
    private val area = Rect(left = 0f, top = 0f, right = 400f, bottom = 100f)

    @Test
    fun `a bar fills its bucket up to the gap, and its height is the count`() {
        assertEquals(
            listOf(barOf(1f..99f, top = 0f), barOf(101f..199f, top = 50f), barOf(301f..399f, top = 50f)),
            barsIn(model.buckets.window),
        )
    }

    @Test
    fun `a zoom cuts the bars at the edge of the plot`() {
        val quarter = model.buckets.window.last / 4

        assertEquals(
            listOf(barOf(0f..199f, top = 0f), barOf(201f..400f, top = 50f)),
            barsIn(quarter / 2..quarter + quarter / 2).map { it.rounded() },
        )
    }

    @Test
    fun `a thin bar keeps most of its width`() {
        assertEquals(listOf(12.5f..87.5f), barsIn(model.buckets.window, gap = 90f).take(1).map { it.left..it.right })
    }

    private fun barsIn(
        window: LongRange,
        gap: Float = 2f,
    ) = bucketBars(
        series = model.bars.series.single(),
        buckets = model.buckets,
        frame = PlotFrame(area, window),
        scale = LinearScale(Bounds(min = 0.0, max = 2.0)),
        gap = gap,
    )

    private fun Rect.rounded() =
        Rect(left = roundOf(left), top = roundOf(top), right = roundOf(right), bottom = roundOf(bottom))

    private fun roundOf(value: Float) = Math.round(value).toFloat()

    private fun barOf(
        sides: ClosedFloatingPointRange<Float>,
        top: Float,
    ) = Rect(left = sides.start, top = top, right = sides.endInclusive, bottom = 100f)
}
