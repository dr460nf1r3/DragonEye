package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.chart.math.TimeDetail
import org.dr460nf1r3.dragoneye.core.chart.math.TimeTicks
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class TimeLabelsTest {
    @Test
    fun `have only the parts that differ`() {
        val time = Instant.parse("2026-03-10T10:05:00.100Z").toEpochMilli()
        val labels = TimeDetail.entries.map { timeLabels(TimeTicks(listOf(time), it), ENGLISH_UTC).single() }

        assertEquals(
            listOf("10:05:00.100", "10:05:00", "10:05", "03/10 10:05", "03/10", "2026-03", "2026"),
            labels,
        )
    }
}
