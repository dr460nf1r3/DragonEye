package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The axis of a histogram. The first cases are ported from
 * public/app/plugins/panel/histogram/Histogram.test.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
class HistogramBucketsTest {
    private val four = listOf(0.0 to 1.0, 1.0 to 2.0, 2.0 to 3.0, 3.0 to 4.0)

    @Test
    fun `the axis goes to the end of the last bucket`() {
        assertEquals(Bounds(min = 0.0, max = 4.0), linear(four).bounds)
    }

    @Test
    fun `the limits of the dashboard are rounded to whole buckets`() {
        assertEquals(Bounds(min = 1.0, max = 2.0), linear(four, min = 0.3, max = 2.5).bounds)
        assertEquals(Bounds(min = 1.0, max = 4.0), linear(four, min = 1.0, max = 3.0).bounds)
    }

    @Test
    fun `a single bucket fills the axis`() {
        assertEquals(Bounds(min = 0.0, max = 10.0), linear(listOf(0.0 to 10.0)).bounds)
        assertEquals(Bounds(min = 100.0, max = 101.0), linear(listOf(100.0 to 101.0)).bounds)
    }

    @Test
    fun `an offset does not cut the first bucket`() {
        assertEquals(Bounds(min = 0.3, max = 2.3), linear(listOf(0.3 to 1.3, 1.3 to 2.3)).bounds)
    }

    @Test
    fun `limits that leave no bucket show all of them`() {
        assertEquals(Bounds(min = 0.0, max = 4.0), linear(four, min = 9.0, max = 7.0).bounds)
    }

    @Test
    fun `the edges start at the first bucket, also where a bucket is missing`() {
        val buckets = linear(listOf(0.0 to 3.0, 9.0 to 12.0))

        assertEquals(listOf("0", "3", "6", "9", "12"), buckets.edgeTexts())
        assertEquals(listOf(0L, 3L), buckets.shares(buckets.starts, 4))
        assertEquals(listOf(1L, 4L), buckets.shares(buckets.ends, 4))
    }

    @Test
    fun `buckets that grow are on a logarithmic axis`() {
        val buckets = histogramBuckets(listOf(1.0 to 2.0, 2.0 to 4.0, 4.0 to 8.0).numbers())!!

        assertEquals(Bounds(min = 1.0, max = 8.0), buckets.bounds)
        assertEquals(2, buckets.base)
        assertEquals(listOf(0L, 1L, 2L), buckets.shares(buckets.starts, 3))
        assertNull(buckets.edges)
    }

    @Test
    fun `growing buckets around zero have the same width, because a logarithm has no zero`() {
        val buckets = histogramBuckets(listOf(-4.0 to -2.0, -2.0 to 2.0, 2.0 to 4.0, 4.0 to 8.0).numbers())!!

        assertNull(buckets.base)
        assertEquals(listOf("-4", "-2", "2", "4", "8"), buckets.edgeTexts())
        assertEquals(listOf(0L, 1L, 2L, 3L), buckets.shares(buckets.starts, 4))
    }

    @Test
    fun `names of buckets are at their limits, and the axis has no room for the additional last one`() {
        val names = listOf("0", "0.5", "1", "+Inf").zip(listOf("0.5", "1", "+Inf", "+Inf"))
        val buckets = histogramBuckets(limitsOf(names))!!

        assertEquals(listOf("0", "0.5", "1", "+Inf"), buckets.edgeTexts())
        assertEquals(listOf(0, 1, 2), buckets.rows)
    }

    @Test
    fun `finds the bucket at a place`() {
        val buckets = linear(listOf(0.0 to 3.0, 3.0 to 6.0, 9.0 to 12.0))
        val places = listOf(0, 2, 3, 5, 7, 9, 12).map { buckets.window.last * it / 12 }

        assertEquals(listOf(0, 0, 1, 1, null, 2, 2), places.map(buckets::indexAt))
    }

    @Test
    fun `without buckets there is no axis`() {
        assertNull(histogramBuckets(emptyList<Pair<Double, Double>>().numbers()))
        assertNull(histogramBuckets(listOf(3.0 to 3.0).numbers()))
    }

    @Test
    fun `a bucket that is smaller than the distance of two numbers still has a place`() {
        val buckets = linear(listOf(1e15 to 1e15 + 0.125, 1e15 + 2 to 1e15 + 2.125), min = 0.1, max = 1e17)

        assertTrue(checkNotNull(buckets.edges).count >= 1)
    }

    private fun linear(
        limits: List<Pair<Double, Double>>,
        min: Double? = null,
        max: Double? = null,
    ) = histogramBuckets(limits.numbers(), min = min, max = max)!!

    private fun List<Pair<Double, Double>>.numbers() = HistogramLimits(this) { numberTextOf(it) }

    private fun HistogramBuckets.shares(
        places: List<Long>,
        parts: Int,
    ) = places.map { Math.round(it.toDouble() * parts / window.last) }

    private fun numberTextOf(value: Double) = if (value % 1 == 0.0) "${value.toLong()}" else "$value"

    private fun HistogramBuckets.edgeTexts() = edges!!.run { (0..count).map(textAt) }
}
