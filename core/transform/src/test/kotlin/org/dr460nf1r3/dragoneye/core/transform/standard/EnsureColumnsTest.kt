package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Series with equal and with other times.
 * Ported from packages/grafana-data/src/transformations/transformers/ensureColumns.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class EnsureColumnsTest {
    private val seriesA = frameOf(times("TheTime", 1000, 2000), numbers("A", 1, 100))
    private val seriesBC =
        frameOf(times("TheTime", 1000, 2000), numbers("B", 2, 200), texts("D", "first", "second"), refId = "B")

    @Test
    fun `joins several series by their time`() {
        val joined = listOf(seriesA, seriesBC).after("ensureColumns").single()

        assertEquals(seriesA.fields + seriesBC.fields.drop(1), joined.fields)
        assertEquals("joinByField-A-B", joined.refId)
    }

    @Test
    fun `does not join a single series and one without the same time`() {
        val withoutTime = frameOf(numbers("B", 2, 200))
        val withOtherTime = frameOf(times("Time", 1000), numbers("C", 1))

        listOf(listOf(seriesA), listOf(seriesA, withoutTime), listOf(seriesA, withOtherTime), emptyList()).forEach {
            assertEquals(it, it.after("ensureColumns"))
        }
    }
}
