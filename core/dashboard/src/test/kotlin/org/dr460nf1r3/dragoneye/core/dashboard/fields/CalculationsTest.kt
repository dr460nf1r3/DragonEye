package org.dr460nf1r3.dragoneye.core.dashboard.fields

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculationsTest {
    @Test
    fun `reads each calculation that gives one number`() {
        val names =
            listOf(
                "lastNotNull",
                "last",
                "firstNotNull",
                "first",
                "min",
                "logmin",
                "max",
                "mean",
                "median",
                "variance",
                "stdDev",
                "sum",
                "count",
                "countAll",
                "range",
                "diff",
                "diffperc",
                "delta",
                "step",
                "changeCount",
                "distinctCount",
                "allIsZero",
                "allIsNull",
                "allValues",
                "uniqueValues",
            )

        assertEquals(Calculation.Standard.entries, names.map(::calculationOf))
        assertEquals(listOf(1, 95, 99).map(Calculation::Percentile), listOf("p1", "p95", "p99").map(::calculationOf))
    }
}
