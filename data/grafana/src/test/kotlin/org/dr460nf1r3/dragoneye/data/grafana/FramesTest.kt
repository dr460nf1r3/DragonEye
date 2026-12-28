package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun `finds the texts of an enumeration in the options of the field too`() {
        val label =
            """{"name": "label", "type": "enum", "config": {"type": {"enum": {"text": ["total", "main"]}}}}"""

        val columns = columnsOf("""{"schema": {"fields": [$label]}, "data": {"values": [[1, 0, null, 7]]}}""")

        assertEquals(listOf(Column.Texts(listOf("main", "total", null, null))), columns)
    }

    @Test
    fun `fills a short column with missing values`() {
        val fields = """[{"name": "a", "type": "number"}, {"name": "b", "type": "string"}]"""

        val short = columnsOf("""{"schema": {"fields": $fields}, "data": {"values": [[1], ["x", "y"]]}}""")
        val empty = columnsOf("""{"schema": {"fields": $fields}}""")

        assertEquals(listOf(Column.Numbers(listOf(1.0, null)), Column.Texts(listOf("x", "y"))), short)
        assertEquals(listOf(Column.Numbers(emptyList()), Column.Texts(emptyList())), empty)
    }

    @Test
    fun `keeps the type of a frame, but not one that the app does not know`() {
        val types =
            mapOf(
                "heatmap-cells" to Frame.Type.HEATMAP_CELLS,
                "heatmap-rows" to Frame.Type.HEATMAP_ROWS,
                "timeseries-long" to Frame.Type.TIME_SERIES_LONG,
                "log-lines" to Frame.Type.LOG_LINES,
                "timeseries-many" to Frame.Type.TIME_SERIES_MULTI,
                "directory-listing" to null,
            )

        assertEquals(
            types,
            types.mapValues { (type, _) -> read("""{"schema": {"meta": {"type": "$type"}, "fields": []}}""").type },
        )
        assertNull(read("""{"schema": {"fields": []}}""").type)
        val shown = mapOf("logs" to Frame.Type.LOG_LINES, "trace" to Frame.Type.SPANS, "graph" to null)
        assertEquals(
            shown,
            shown.mapValues { (view, _) ->
                read("""{"schema": {"meta": {"preferredVisualisationType": "$view"}, "fields": []}}""").type
            },
        )
    }

    @Test
    fun `keeps what the data source says about a field`() {
        val config =
            """
            {"displayNameFromDS": "Load", "unit": "percent", "min": 0, "max": "100", "fieldMinMax": true,
             "custom": {"fillOpacity": 20}, "thresholds": {"mode": "absolute", "steps": [{"value": null, "color": "red"}]}}
            """.trimIndent()
        val field =
            read("""{"schema": {"fields": [{"name": "v", "type": "number", "config": $config}]}}""").fields.single()

        assertEquals("Load", field.displayName)
        assertEquals(
            FieldOptions(
                unit = "percent",
                min = 0.0,
                max = 100.0,
                thresholds = Thresholds(Thresholds.Mode.ABSOLUTE, listOf(Thresholds.Step(null, "red"))),
                graph = GraphStyle(fillOpacity = 20),
                hasOwnRange = true,
            ),
            field.options,
        )
    }

    /** One long column and many empty ones would become billions of missing values. */
    @Test
    fun `refuses a frame that would grow to too many cells`() {
        val fields = List(5_000) { FrameJson.FieldJson(name = "$it", type = "number") }
        val long = List(1_001) { JsonPrimitive(it) }
        val values = listOf(long) + List(4_999) { emptyList() }
        val frame = FrameJson(FrameJson.Schema(fields = fields), FrameJson.Content(values = values))

        assertEquals(Outcome.Failure(StackError.TooManyRows(1_000)), frameOf("A", frame))
    }

    @Test
    fun `an answer that is nested too deep is not the expected one`() {
        val deep = "[".repeat(200_000) + "]".repeat(200_000)
        val frame = """{"schema": {"fields": [{"name": "a", "type": "other"}]}, "data": {"values": [[$deep]]}}"""

        val error = (decode<FrameJson>(frame, subject = "The frame") as Outcome.Failure).error

        assertEquals(StackError.Malformed("The frame is not the expected JSON: It is nested too deep."), error)
    }

    private fun read(frame: String): Frame =
        frameOf("A", decode<FrameJson>(frame, subject = "The frame").value()).value()

    private fun columnsOf(frame: String): List<Column> = read(frame).fields.map { it.column }
}
