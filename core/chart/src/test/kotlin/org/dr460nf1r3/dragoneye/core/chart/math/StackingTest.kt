package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import org.junit.Assert.assertEquals
import org.junit.Test

/** Some cases are ported from packages/grafana-ui/src/components/uPlot/utils.test.ts of Grafana 13.4.0 (Apache-2.0). */
class StackingTest {
    @Test
    fun `each series starts at the top of the one below`() {
        val (first, second) = stackOf(samplesOf(1.0, 2.0), samplesOf(10.0, 20.0))

        assertEquals(extentsOf(0.0 to 1.0, 0.0 to 2.0), first)
        assertEquals(extentsOf(1.0 to 11.0, 2.0 to 22.0), second)
    }

    @Test
    fun `series that are mostly negative have their own stack`() {
        val stacked = stackOf(samplesOf(5.0, 5.0), samplesOf(-3.0, -3.0), samplesOf(2.0, 2.0), samplesOf(-1.0, 0.0))

        assertEquals(
            extentsOf(0.0 to 5.0, 0.0 to -3.0, 5.0 to 7.0, -3.0 to -4.0),
            stacked.map { it.first() },
        )
    }

    @Test
    fun `one negative value of a positive series lowers the stack`() {
        val stacked = stackOf(samplesOf(5.0, 5.0, 5.0), samplesOf(1.0, -2.0, 1.0))

        assertEquals(extentsOf(5.0 to 6.0, 5.0 to 3.0, 5.0 to 6.0), stacked.last())
    }

    @Test
    fun `a missing value has no height if another series has one`() {
        val (below, above) = stackOf(samplesOf(1.0, null, Double.NaN, null), samplesOf(4.0, 4.0, 4.0, null))

        assertEquals(extentsOf(0.0 to 1.0, 0.0 to 0.0, 0.0 to 0.0) + null, below)
        assertEquals(extentsOf(1.0 to 5.0, 0.0 to 4.0, 0.0 to 4.0) + null, above)
    }

    @Test
    fun `series with other times are stacked at all of them`() {
        val late = listOf(TimedValue(10, 5.0), TimedValue(20, 6.0))
        val (below, above) = stack(listOf(late, samplesOf(1.0, 1.0)).map { StackedSeries(it, "a") }, Mode.NORMAL)

        assertEquals(listOf(0L, 10, 20), above.map { it.time })
        assertEquals(extentsOf(0.0 to 0.0, 0.0 to 5.0, 0.0 to 6.0), below.map { it.value })
        assertEquals(extentsOf(0.0 to 1.0, 5.0 to 6.0, 6.0 to 6.0), above.map { it.value })
    }

    @Test
    fun `percent stacking fills one at each time`() {
        val (first, second) = stackOf(samplesOf(1.0, 30.0), samplesOf(3.0, 10.0), mode = Mode.PERCENT)

        assertEquals(extentsOf(0.0 to 0.25, 0.0 to 0.75), first)
        assertEquals(extentsOf(0.25 to 1.0, 0.75 to 1.0), second)
    }

    @Test
    fun `percent stacking of negative values goes down to minus one`() {
        val (first, second) = stackOf(samplesOf(-1.0), samplesOf(-3.0), mode = Mode.PERCENT)

        assertEquals(extentsOf(0.0 to -0.25), first)
        assertEquals(extentsOf(-0.25 to -1.0), second)
    }

    @Test
    fun `percent stacking of zeros is zero`() {
        assertEquals(extentsOf(0.0 to 0.0), stackOf(samplesOf(0.0), samplesOf(0.0), mode = Mode.PERCENT).last())
    }

    @Test
    fun `series of other groups start at zero`() {
        val groups = listOf("a", null, "b", null)
        val stacked = stack(groups.map { StackedSeries(samplesOf(2.0), it) }, Mode.NORMAL)

        assertEquals(List(groups.size) { Extent(base = 0.0, top = 2.0) }, stacked.map { it.single().value })
    }

    private fun stackOf(
        vararg series: List<TimedValue<Double>>,
        mode: Mode = Mode.NORMAL,
    ) = stack(series.map { StackedSeries(it, "a") }, mode).map { samples -> samples.map { it.value } }

    private fun extentsOf(vararg ends: Pair<Double, Double>): List<Extent?> =
        ends.map { (base, top) -> Extent(base = base, top = top) }
}
