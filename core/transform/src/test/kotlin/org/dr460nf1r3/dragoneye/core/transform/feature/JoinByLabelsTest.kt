package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * One label has the names of the columns.
 *
 * Some cases are ported from public/app/features/transformers/joinByLabels/joinByLabels.test.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
class JoinByLabelsTest {
    private val input =
        listOf(
            series("A", "what" to "Temp", "cluster" to "A", "job" to "J1"),
            series("B", "what" to "Temp", "cluster" to "B", "job" to "J1"),
            frameOf(
                times("Time", 22, 28),
                numbers("Value", 22, 77).labeled("what" to "Speed", "cluster" to "B", "job" to "J1"),
                refId = "C",
            ),
        )

    @Test
    fun `joins the series that have the same other labels`() {
        val expected =
            frameOf(
                texts("cluster", "A", "A", "B", "B"),
                texts("job", "J1", "J1", "J1", "J1"),
                numbers("Temp", 10, 200, 10, 200),
                numbers("Speed", null, null, 22, 77),
                refId = "joinByLabels-A-B-C",
            )

        assertEquals(listOf(expected), input.after(JOIN, options = """{"value": "what"}"""))
    }

    @Test
    fun `the result has the static ID of the options`() {
        val joined = input.after(JOIN, options = """{"value": "what", "refId": "test"}""")

        assertEquals("test", joined.single().refId)
    }

    @Test
    fun `frames without the label are an error`() {
        val unlabeled = listOf(frameOf(times("Time", 1, 2), numbers("Value", 10, 200)))

        assertEquals(
            "No labels in result",
            unlabeled.problemOf(JOIN, options = """{"value": "what", "refId": "T-A"}"""),
        )
        assertEquals("Value label not found", input.problemOf(JOIN, options = """{"value": "where"}"""))
        assertEquals("No value label configured", input.problemOf(JOIN))
    }

    @Test
    fun `series with the same chosen labels are below each other`() {
        val joined = input.after(JOIN, options = """{"value": "what", "join": ["job", "what", "zone"]}""").single()

        assertEquals(
            listOf(
                texts("job", "J1", "J1", "J1", "J1"),
                texts("zone", null, null, null, null),
                numbers("Temp", 10, 200, 10, 200),
                numbers("Speed", 22, 77, null, null),
            ),
            joined.fields,
        )
    }

    @Test
    fun `a column with values of two types is a text`() {
        val flagged = frameOf(texts("Value", "off").labeled("what" to "Temp"))
        val joined = (listOf(series("A", "what" to "Temp")) + flagged).after(JOIN, options = """{"value": "what"}""")

        assertEquals(listOf(texts("Temp", "10", "200", "off")), joined.single().fields)
    }

    private fun series(
        refId: String,
        vararg labels: Pair<String, String>,
    ) = frameOf(times("Time", 1, 2), numbers("Value", 10, 200).labeled(*labels), refId = refId)

    private companion object {
        const val JOIN = "joinByLabels"
    }
}
