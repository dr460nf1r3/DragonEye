package org.dr460nf1r3.dragoneye.feature.silences.template

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationUnitTest {
    @Test
    fun `the dialog opens with the largest unit that needs no fraction`() {
        val units = mapOf(30 to DurationUnit.MINUTES, 90 to DurationUnit.MINUTES, 120 to DurationUnit.HOURS)

        assertEquals(units, units.keys.associateWith(::unitOf))
        assertEquals(DurationUnit.DAYS, unitOf(2880))
    }

    @Test
    fun `a number is from one minute to ten years`() {
        assertEquals(180, DurationUnit.HOURS.minutesOf(" 3 "))
        assertEquals(3650 * 1440, DurationUnit.DAYS.minutesOf("3650"))
        val refused = listOf("", "0", "-1", "1.5", "3651", "99999999999")
        assertEquals(emptyList<String>(), refused.filter { DurationUnit.DAYS.minutesOf(it) != null })
    }
}
