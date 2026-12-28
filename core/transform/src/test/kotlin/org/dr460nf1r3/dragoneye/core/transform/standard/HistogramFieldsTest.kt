package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from packages/grafana-data/src/transformations/transformers/histogram.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class HistogramFieldsTest {
    @Test
    fun `fills the gaps between the buckets of a native histogram`() {
        val heatmap = cells(minima = listOf(512, 2048), maxima = listOf(1024, 4096), counts = listOf(10, 10))

        val expected =
            HistogramFields(
                xMin = numbers("xMin", 512, 1024, 2048),
                xMax = numbers("xMax", 1024, 2048, 4096),
                counts = listOf(numbers("count", 10, 0, 10)),
            )
        assertEquals(expected, histogramFieldsOf(heatmap))
    }

    @Test
    fun `fills the gaps between limits with rounding errors and adds the counts of all times`() {
        val minima = listOf(5.132424409507534e-5, 5.596948505887885e-5, 6.103515625e-5, 7.25834420778028e-5)
        val maxima = listOf(5.596948505887885e-5, 6.103515625e-5, 6.655930985505723e-5, 7.915280484930479e-5)
        val heatmap = cells(minima = minima + minima, maxima = maxima + maxima, counts = List(8) { it + 1 })

        val found = histogramFieldsOf(heatmap)
        val limits = maxima.take(3) + 7.25834420778028e-5 + maxima.last()
        assertEquals(numbers("xMax", *limits.toTypedArray()), found?.xMax)
        assertEquals(numbers("xMin", *(minima.take(3) + maxima[2] + minima.last()).toTypedArray()), found?.xMin)
        assertEquals(listOf(numbers("count", 6, 8, 10, 0, 12)), found?.counts)
    }

    @Test
    fun `stops to fill a very large gap`() {
        val two = cells(minima = listOf(0.001, 1000), maxima = listOf(0.00101, 1010), counts = listOf(10, 20))
        val three =
            cells(minima = listOf(0.001, 1000, 2000), maxima = listOf(0.00101, 1010, 2020), counts = listOf(10, 20, 30))

        listOf(two, three).forEach { heatmap ->
            val counts = histogramFieldsOf(heatmap)?.run { counts.single() }
            assertEquals(numbers("count", 10, *Array(999) { 0 }), counts)
        }
    }

    @Test
    fun `adds the times of each bucket of a heatmap`() {
        val heatmap =
            frameOf(times("Time", 1, 2), numbers("10", 1, 2), numbers("+Inf", null, 5))
                .copy(type = Frame.Type.HEATMAP_ROWS)

        val expected =
            HistogramFields(
                xMin = texts("xMin", "0", "10", "+Inf"),
                xMax = texts("xMax", "10", "+Inf", "+Inf"),
                counts = listOf(numbers("count", 3, 5, 0)),
            )
        assertEquals(expected, histogramFieldsOf(heatmap))
    }

    @Test
    fun `calculates a missing limit from the other one`() {
        val counts = numbers("n", 7, 8)
        val both = HistogramFields(xMin = numbers("xMin", 1, 3), xMax = numbers("xMax", 3, 5), counts = listOf(counts))

        assertEquals(both, histogramFieldsOf(frameOf(numbers("xMin", 1, 3), numbers("xMax", 3, 5), counts)))
        assertEquals(both, histogramFieldsOf(frameOf(numbers("xMin", 1, 3), counts)))
        assertEquals(both, histogramFieldsOf(frameOf(numbers("xMax", 3, 5), counts)))
    }

    @Test
    fun `other frames are no histogram`() {
        val frames =
            listOf(
                frameOf(numbers("xMin", 1), numbers("n", 7)),
                frameOf(numbers("xMin", 1), numbers("xMax", 2)),
                frameOf(numbers("n", 7)),
                frameOf(numbers("n", 7)).copy(type = Frame.Type.HEATMAP_CELLS),
                frameOf().copy(type = Frame.Type.HEATMAP_ROWS),
            )

        frames.forEach { assertEquals(null, histogramFieldsOf(it)) }
    }

    @Test
    fun `joins histograms with other buckets`() {
        val first =
            HistogramFields(
                xMin = numbers("xMin", 1, 3, 4),
                xMax = numbers("xMax", 2, 4, 5),
                counts = listOf(numbers("count", 1, 2, 3)),
            )
        val second =
            HistogramFields(
                xMin = numbers("xMin", 2, 3, 6),
                xMax = numbers("xMax", 3, 4, 7),
                counts = listOf(numbers("count", 4, 5, 6)),
            )

        val joined =
            HistogramFields(
                xMin = numbers("xMin", 1, 2, 3, 4, 6),
                xMax = numbers("xMax", 2, 3, 4, 5, 7),
                counts = listOf(numbers("count", 1, 0, 2, 3, 0), numbers("count", 0, 4, 5, 0, 6)),
            )
        assertEquals(joined, joinHistograms(listOf(first, second)))
        assertEquals(first.copy(counts = first.counts + first.counts), joinHistograms(listOf(first, first)))
        assertEquals(first, joinHistograms(listOf(first)))
        assertEquals(null, joinHistograms(emptyList()))
    }

    @Test
    fun `the bucket sizes are those of Grafana`() {
        assertEquals(94, HISTOGRAM_BUCKET_SIZES.size)
        assertEquals(listOf(1e-9, 2e-9, 2.5e-9, 4e-9, 5e-9), HISTOGRAM_BUCKET_SIZES.take(5))
        assertEquals(
            listOf(0.5, 1.0, 2.0, 4.0, 5.0, 10.0, 20.0, 25.0),
            HISTOGRAM_BUCKET_SIZES.dropWhile { it < 0.5 }.take(8),
        )
        assertEquals(5e9, HISTOGRAM_BUCKET_SIZES.last(), 0.0)
        assertEquals(
            listOf(20.0, 30.0),
            listOf(roundedDownTo(value = 27.0, increment = 10.0), roundedUpTo(value = 27.0, increment = 10.0)),
        )
    }

    @Test
    fun `joins the buckets of Prometheus, whose limits are texts`() {
        val both = joinHistograms(listOf(rows("10" to 3, "+Inf" to 5), rows("10" to 1, "+Inf" to 7)))

        assertEquals(texts("xMin", "0", "10"), both?.xMin)
        assertEquals(texts("xMax", "10", "+Inf"), both?.xMax)
        assertEquals(listOf(listOf(3.0, 5.0), listOf(1.0, 7.0)), both?.run { counts.map { it.numberValues() } })
    }

    @Test
    fun `joins buckets of Prometheus with other limits`() {
        val both = joinHistograms(listOf(rows("10" to 3, "+Inf" to 5), rows("5" to 1, "10" to 2, "+Inf" to 7)))

        assertEquals(texts("xMin", "0", "0", "10"), both?.xMin)
        assertEquals(texts("xMax", "5", "10", "+Inf"), both?.xMax)
        assertEquals(
            listOf(listOf(0.0, 3.0, 5.0), listOf(1.0, 2.0, 7.0)),
            both?.run { counts.map { it.numberValues() } },
        )
    }

    private fun rows(vararg buckets: Pair<String, Int>): HistogramFields {
        val fields = listOf(times("Time", 1)) + buckets.map { (limit, count) -> numbers(limit, count) }
        return checkNotNull(histogramFieldsOf(frameOf(*fields.toTypedArray()).copy(type = Frame.Type.HEATMAP_ROWS)))
    }

    private fun cells(
        minima: List<Number>,
        maxima: List<Number>,
        counts: List<Number>,
    ): Frame {
        val fields: List<Field> =
            listOf(
                numbers("yMin", *minima.toTypedArray()),
                numbers("yMax", *maxima.toTypedArray()),
                numbers("count", *counts.toTypedArray()),
            )
        return frameOf(*fields.toTypedArray()).copy(type = Frame.Type.HEATMAP_CELLS)
    }
}
