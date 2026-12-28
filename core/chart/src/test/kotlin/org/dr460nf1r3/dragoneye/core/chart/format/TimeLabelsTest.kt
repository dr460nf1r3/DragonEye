package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.chart.math.TimeDetail
import org.dr460nf1r3.dragoneye.core.chart.math.TimeTicks
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/**
 * The formats are ported from packages/grafana-data/src/datetime/formats.test.ts of Grafana 13.4.0 (Apache-2.0). The
 * app has no formats of a browser.
 */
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
