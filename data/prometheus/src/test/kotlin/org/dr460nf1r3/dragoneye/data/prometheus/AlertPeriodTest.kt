package org.dr460nf1r3.dragoneye.data.prometheus

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

private val STEP = Duration.ofSeconds(15)

class AlertPeriodTest {
    @Test
    fun `a step without a sample ends the period`() {
        val expected =
            listOf(AlertPeriod(start = second(0), end = second(30)), AlertPeriod(start = second(60), end = second(75)))

        assertEquals(
            expected,
            periodsOf(listOf(second(60), second(0), second(15), second(30), second(75)), STEP, lastStep = second(150)),
        )
    }

    @Test
    fun `a period has no end while the alert is active`() {
        assertEquals(
            listOf(AlertPeriod(start = second(135), end = null)),
            periodsOf(listOf(second(135), second(150)), STEP, lastStep = second(150)),
        )
    }

    @Test
    fun `an alert that is shorter than the step is a point`() {
        assertEquals(
            listOf(AlertPeriod(start = second(45), end = second(45))),
            periodsOf(listOf(second(45)), STEP, lastStep = second(150)),
        )
    }

    private fun second(seconds: Long) = Instant.ofEpochSecond(1_800_000_000 + seconds)
}
