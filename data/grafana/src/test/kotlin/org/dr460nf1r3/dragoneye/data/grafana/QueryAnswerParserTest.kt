package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QueryAnswerParserTest {
    @Test
    fun `an automatic legend leaves out the labels that all series of the query have`() {
        val targets = arrayOf(target("Up", legend = "__auto"), target("Load", legend = "__auto"))

        val frames = parse("query-auto-legend", *targets).value().frames

        val names = frames.groupBy(keySelector = { it.refId }, valueTransform = { it.fields.last().displayName })
        assertEquals("""{instance="127.0.0.1:9090", job="prometheus"}""", names.getValue("Up").first())
        val alone = """{__name__="node_load1", instance="127.0.0.1:9100", job="node"}"""
        assertEquals(listOf(alone), names["Load"])
    }

    // Grafana shows the first frame of a table panel, so the order decides what the user sees.
    @Test
    fun `the tables come after the series`() {
        val data = parse("query-two-tables", target("Up", format = "table"), target("Name")).value()

        assertEquals(listOf("Name", "Up"), data.frames.map { it.refId })
        assertEquals(
            "Value",
            data.frames
                .last()
                .fields
                .last()
                .name,
        )
    }

    @Test
    fun `reads the series in the order of the queries`() {
        val data = parse("query-series", target("Second"), target("First")).value()

        assertEquals(listOf("Second", "First", "First"), data.frames.map { it.refId })
        val (time, value) = data.frames.first().fields
        assertEquals("minus", value.displayName)
        assertEquals("127.0.0.1:9090", value.labels["instance"])
        assertEquals(Column.Numbers(List(4) { -1.0 }), value.column)
        val times = (time.column as Column.Times).epochMilliseconds.filterNotNull()
        assertEquals(listOf(15_000L), times.zipWithNext { a, b -> b - a }.distinct())
        assertTrue(data.errors.isEmpty())
    }

    @Test
    fun `a broken query does not hide the result of the other one`() {
        val data = parse("query-one-broken", target("Good"), target("Broken"), status = 400).value()

        assertEquals(listOf("Good"), data.frames.map { it.refId })
        assertEquals(setOf("Broken"), data.errors.keys)
        assertTrue(data.errors.getValue("Broken").endsWith("parse error: unclosed left parenthesis"))
    }

    @Test
    fun `the call fails with the message of the query when no query works`() {
        val error = failure(parse("query-all-broken", target("A"), status = 400)) as StackError.QueryFailed

        assertTrue(error.message, error.message.endsWith("parse error: unclosed left parenthesis"))
    }

    @Test
    fun `the call fails with the message of Grafana when it refuses the request`() {
        val expected = StackError.QueryFailed("Query does not contain a valid data source identifier")

        assertEquals(expected, failure(parse("query-refused", target("A"), status = 400)))
    }

    @Test
    fun `a data source that does not answer is an error of the server and not of the query`() {
        val answer = ApiResponse(400, """{"results":{"A":{"status":502,"error":"connection refused"}}}""")

        val error = failure(QueryAnswerParser(listOf(target("A"))).parse(answer))

        assertEquals(StackError.Server(502, "connection refused"), error)
    }

    @Test
    fun `reads the numbers that JSON does not have`() {
        val data = parse("query-not-numbers", target("NaN"), target("Inf"), target("NegInf")).value()

        val numbers =
            data.frames.associate { it.refId to (it.fields.last().column as Column.Numbers).values.distinct() }
        val expected =
            mapOf(
                "NaN" to listOf(Double.NaN),
                "Inf" to listOf(Double.POSITIVE_INFINITY),
                "NegInf" to listOf(Double.NEGATIVE_INFINITY),
            )
        assertEquals(expected, numbers)
    }

    @Test
    fun `a missing value is not NaN`() {
        val answer =
            frame(
                fields = """{"name": "v", "type": "number"}""",
                values = """[[1, null, null]], "entities": [{"NaN": [2]}]""",
            )

        val column = parseText(answer).value().singleColumn()
        assertEquals(Column.Numbers(listOf(1.0, null, Double.NaN)), column)
    }

    @Test
    fun `a query without data gives no frame`() {
        assertEquals(PanelData(emptyList(), emptyMap()), parse("query-no-data", target("A")).value())
    }

    @Test
    fun `reads texts and booleans, and shows other types as text`() {
        assertEquals(
            Column.Texts(listOf("a")),
            parse("query-text", target("A"))
                .value()
                .frames
                .single()
                .fields[1]
                .column,
        )
        val booleans =
            parseText(frame(fields = """{"name": "b", "type": "boolean"}""", values = "[[true, null]]")).value()
        assertEquals(Column.Booleans(listOf(true, null)), booleans.singleColumn())
        val other =
            parseText(frame(fields = """{"name": "o", "type": "other"}""", values = """[[{"a": 1}, null]]""")).value()
        assertEquals(Column.Texts(listOf("""{"a":1}""", null)), other.singleColumn())
    }

    @Test
    fun `the instant series of a table query become one table`() {
        val table = parse("query-table", target("A", format = "table")).value().frames.single()

        assertEquals(listOf("Time", "__name__", "instance", "job", "Value"), table.fields.map { it.name })
        val jobs = (table.fields[3].column as Column.Texts).values.toSet()
        assertEquals(setOf<String?>("alertmanager", "grafana", "missing", "node", "prometheus"), jobs)
    }

    @Test
    fun `the value columns of two tables have different names`() {
        val targets = arrayOf(target("Up", format = "table"), target("Name", format = "table"))

        val tables = parse("query-two-tables", *targets).value().frames

        assertEquals(listOf("Value #Up", "Value #Name"), tables.map { it.fields.last().name })
        assertEquals(listOf(4, 1), tables.map(::lengthOf))
    }

    @Test
    fun `names the field that breaks the promise of the API`() {
        val answers =
            mapOf(
                "<html>" to "JSON",
                "{}" to "results",
                frame(fields = """{"name": "v"}, {"name": "w"}""", values = "[[1]]") to "columns",
                frame(fields = """{"name": "v", "type": "number"}""", values = """[["abc"]]""") to "v",
            )

        answers.forEach { (answer, reason) ->
            val error = failure(parseText(answer)) as StackError.Malformed
            assertTrue("$answer gave ${error.detail}", reason in error.detail)
        }
    }

    private fun parse(
        fixture: String,
        vararg targets: Target,
        status: Int = 200,
    ) = QueryAnswerParser(targets.toList()).parse(ApiResponse(status, recorded(fixture)))

    private fun parseText(answer: String) = QueryAnswerParser(listOf(target("A"))).parse(ApiResponse(200, answer))

    private fun failure(outcome: Outcome<PanelData>) = (outcome as Outcome.Failure).error

    private fun PanelData.singleColumn() =
        frames
            .single()
            .fields
            .single()
            .column

    private fun lengthOf(frame: Frame) = (frame.fields.first().column as Column.Times).epochMilliseconds.size

    private fun frame(
        fields: String,
        values: String,
    ) = """{"results": {"A": {"frames": [{"schema": {"fields": [$fields]}, "data": {"values": $values}}]}}}"""

    private fun target(
        refId: String,
        format: String = "time_series",
        legend: String? = null,
    ) = Target(
        refId = refId,
        sourceUid = "prometheus",
        expression = "",
        legend = legend,
        isInstant = false,
        isRange = true,
        format = format,
        minStep = null,
        model = JsonObject(emptyMap()),
    )
}
