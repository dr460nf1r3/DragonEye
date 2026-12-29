package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.testing.fakes.cpuTimeOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class StatusHistorySpeedTest {
    @Test
    fun `the most samples that a screen can show are blocks in a short time`() {
        val rows = Array(500) { row -> seriesOf("row $row", List(1_000) { (it % 7).toDouble() }) }
        val fields = fieldsOf(*rows)

        val time = cpuTimeOf { assertEquals(500, statusHistoryModel(fields, null, ENGLISH_UTC).rows.size) }

        assertShort(time)
    }

    @Test
    fun `too many samples are counted in a short time`() {
        val values = List(200_000) { 1.0 }
        val rows = Array(25) { row -> seriesOf("row $row", values) }
        val fields = fieldsOf(*rows)

        val time = cpuTimeOf { assertEquals(200_000, samplesInRow(fields, window = null)) }

        assertShort(time)
    }

    private fun assertShort(time: Duration) {
        assertTrue("$time", time < 3.seconds)
    }
}
