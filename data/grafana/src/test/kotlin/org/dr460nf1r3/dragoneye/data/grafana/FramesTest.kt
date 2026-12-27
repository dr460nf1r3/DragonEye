package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The first two cases are ported from `packages/grafana-data/src/dataframe/DataFrameJSON.test.ts` of Grafana 13.4.0
 * (Apache-2.0).
 */
class FramesTest {
    @Test
    fun `decodes the values that JSON does not have`() {
        val columns =
            columnsOf(
                """
                {"schema": {"fields": [{"name": "time", "type": "time"}, {"name": "value", "type": "number"},
                  {"name": "other", "type": "number"}]},
                 "data": {"values": [[100, 200, 300], [1, 2, 3], [1, 2, 3]],
                  "entities": [null, {"NaN": [0], "Inf": [1], "Undef": [2]}, {"NegInf": [2]}]}}
                """.trimIndent(),
            )

        val expected =
            listOf(
                Column.Times(listOf(100, 200, 300)),
                Column.Numbers(listOf(Double.NaN, Double.POSITIVE_INFINITY, null)),
                Column.Numbers(listOf(1.0, 2.0, Double.NEGATIVE_INFINITY)),
            )
        assertEquals(expected, columns)
    }

    @Test
    fun `replaces the numbers of an enumeration with its texts`() {
        val columns =
            columnsOf(
                """
                {"schema": {"fields": [{"name": "time", "type": "time"}, {"name": "value", "type": "number"}]},
                 "data": {"values": [[100, 200, 300, 400], [1, 0, 2, 1]], "enums": [null, ["foo", "bar", "baz"]]}}
                """.trimIndent(),
            )

        assertEquals(Column.Texts(listOf("bar", "foo", "baz", "bar")), columns.last())
    }

    @Test
    fun `fills a short column with missing values`() {
        val fields = """[{"name": "a", "type": "number"}, {"name": "b", "type": "string"}]"""

        val short = columnsOf("""{"schema": {"fields": $fields}, "data": {"values": [[1], ["x", "y"]]}}""")
        val empty = columnsOf("""{"schema": {"fields": $fields}}""")

        assertEquals(listOf(Column.Numbers(listOf(1.0, null)), Column.Texts(listOf("x", "y"))), short)
        assertEquals(listOf(Column.Numbers(emptyList()), Column.Texts(emptyList())), empty)
    }

    private fun columnsOf(frame: String): List<Column> {
        val decoded = decode<FrameJson>(frame, subject = "The frame").value()
        return frameOf("A", decoded).value().fields.map { it.column }
    }
}
