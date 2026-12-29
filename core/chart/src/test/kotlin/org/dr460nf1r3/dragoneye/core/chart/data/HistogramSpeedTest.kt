package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.dr460nf1r3.dragoneye.testing.fakes.cpuTimeOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

class HistogramSpeedTest {
    @Test
    fun `the values of the largest result are counted in a short time`() {
        val columns =
            List(24) { index ->
                columnOf("$index", Column.Numbers(List(200_000) { (it * 31L % 100_003).toDouble() }))
            }
        val largest = Frame(refId = "A", name = null, fields = listOf(timesOf(200_000)) + columns)
        val content = HistogramContent(NO_LEGEND)
        val fields = fieldsOf(largest, panel = panelOf(content))

        val time =
            cpuTimeOf {
                val model = histogramOf(fields, content, ENGLISH_UTC).model!!
                assertEquals(
                    200_000.0,
                    model.bars.series
                        .first()
                        .samples
                        .sumOf { it.value ?: 0.0 },
                    0.0,
                )
            }

        assertTrue("$time", time < 5.seconds)
    }
}
