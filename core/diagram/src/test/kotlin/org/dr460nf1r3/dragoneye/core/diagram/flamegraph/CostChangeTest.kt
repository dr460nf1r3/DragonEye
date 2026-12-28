package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from packages/grafana-flamegraph/src/FlameGraph/FlameGraphTooltip.test.tsx of Grafana 13.4.0 (Apache-2.0). */
class CostChangeTest {
    private val change = CostChange(baseline = 200.0, comparison = 100.0)

    @Test
    fun `compares the shares and not the values`() {
        assertEquals(0.45, change.shareBefore(90.0), 0.0)
        assertEquals(0.4, change.shareAfter(40.0), 0.0)
        assertEquals(-0.1111, change.between(before = 90.0, after = 40.0), 0.0001)
        assertEquals(0.0, change.between(before = 50.0, after = 25.0), 0.0)
    }

    @Test
    fun `a function can be new or gone`() {
        assertEquals(Double.POSITIVE_INFINITY, change.between(before = 0.0, after = 1.0), 0.0)
        assertEquals(-1.0, change.between(before = 10.0, after = 0.0), 0.0)
        assertEquals(0.0, change.between(before = 0.0, after = 0.0), 0.0)
    }

    @Test
    fun `a profile without costs has no shares`() {
        assertEquals(0.0, CostChange(baseline = 0.0, comparison = 0.0).shareBefore(3.0), 0.0)
    }
}
