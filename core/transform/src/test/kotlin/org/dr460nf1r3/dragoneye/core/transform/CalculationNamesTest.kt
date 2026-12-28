package org.dr460nf1r3.dragoneye.core.transform

import org.dr460nf1r3.dragoneye.core.dashboard.fields.calculationOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculationNamesTest {
    @Test
    fun `each calculation has the ID that a dashboard uses`() {
        val all = Calculation.Standard.entries + listOf(1, 2, 3, 11, 21, 99).map(Calculation::Percentile)

        assertEquals(all, all.map { calculationOf(it.naming().id) })
    }

    @Test
    fun `a percentile has its ordinal number`() {
        val names = listOf(1, 2, 3, 11, 12, 13, 21, 95).map { Calculation.Percentile(it).naming().name }

        assertEquals(listOf("1st", "2nd", "3rd", "11th", "12th", "13th", "21st", "95th").map { "$it %" }, names)
    }
}
