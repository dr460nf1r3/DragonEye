package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from public/app/plugins/panel/heatmap/utils.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class BucketLimitsTest {
    private val rising = listOf(2.0, 4.0, 6.0, 8.0)
    private val doubling = listOf(1.0, 2.0, 4.0)

    @Test
    fun `expands a linear range by a bucket on the side of the values`() {
        assertEquals(0.0 to 8.0, endsOf(rising, BucketSide.BELOW, Scale.Linear))
        assertEquals(2.0 to 10.0, endsOf(rising, BucketSide.ABOVE, Scale.Linear))
        assertEquals(1.0 to 9.0, endsOf(rising, BucketSide.AROUND, Scale.Linear))
    }

    @Test
    fun `expands a logarithmic range by the factor of the buckets`() {
        val scale = Scale.Logarithmic(2)

        assertEquals(0.5 to 4.0, endsOf(doubling, BucketSide.BELOW, scale))
        assertEquals(1.0 to 8.0, endsOf(doubling, BucketSide.ABOVE, scale))
        assertEquals(0.70710678118655 to 5.6568542494924, endsOf(doubling, BucketSide.AROUND, scale))
    }

    @Test
    fun `a bucket ends where the next one starts, also if they differ in size`() {
        assertEquals(
            listOf(1.0 to 5.0, 5.0 to 10.0, 10.0 to 15.0),
            bucketLimits(listOf(1.0, 5.0, 10.0), BucketSide.ABOVE, Scale.Linear),
        )
    }

    @Test
    fun `a single bucket has the size 1 or one power`() {
        assertEquals(3.0 to 4.0, endsOf(listOf(3.0), BucketSide.ABOVE, Scale.Linear))
        assertEquals(0.3 to 3.0, endsOf(listOf(3.0), BucketSide.BELOW, Scale.Logarithmic(10)))
    }

    @Test
    fun `a symmetric scale grows on both sides of zero`() {
        val (low, high) =
            endsOf(
                listOf(-10.0, 0.0, 10.0),
                BucketSide.AROUND,
                Scale.SymmetricLogarithmic(base = 10, linearThreshold = 1.0),
            )

        assertEquals(-low, high, 1e-9)
        assertEquals(44.883, high, 0.001)
    }

    private fun endsOf(
        values: List<Double>,
        side: BucketSide,
        scale: Scale,
    ) = bucketLimits(values, side, scale).run { first().first to last().second }
}
