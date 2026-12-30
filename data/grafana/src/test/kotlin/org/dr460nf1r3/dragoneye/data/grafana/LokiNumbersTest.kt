package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.junit.Assert.assertEquals
import org.junit.Test

/** Grafana gives one frame for each series of a LogQL query, also for an instant query. */
class LokiNumbersTest {
    private val series = listOf(series("web", number = 3), series("db", number = 1), series("mail", number = 2))

    @Test
    fun `an instant answer with three series is one table with three rows`() {
        val table = parse(target("A", format = "table", legend = "__auto"), series).single()

        assertEquals(listOf("Time", "app", "job", "Value"), table.fields.map { it.name })
        assertEquals(Column.Texts(listOf("web", "db", "mail")), table.fields[1].column)
        assertEquals(Column.Numbers(listOf(3.0, 1.0, 2.0)), table.fields.last().column)
    }

    /** The name that Loki gives has all labels, and none of them is the name of a metric. */
    @Test
    fun `an automatic legend has only the labels that are different`() {
        val names = names(parse(target("A", legend = "__auto"), series))

        assertEquals(listOf("""{app="web"}""", """{app="db"}""", """{app="mail"}"""), names)
        assertEquals(
            listOf("""{app="web", job="syslog"}"""),
            names(parse(target("A", legend = "__auto"), series.take(1))),
        )
    }

    @Test
    fun `a panel without an automatic legend keeps the names of Loki`() {
        val names = names(parse(target("A"), series))

        assertEquals("""{app="web", job="syslog"}""", names.first())
    }

    /** A table of lines is already one frame. */
    @Test
    fun `lines do not become a table of labels`() {
        val lines =
            """{"schema": {"fields": [{"name": "Line", "type": "string"}]}, "data": {"values": [["started"]]}}"""

        val frame = parse(target("A", format = "table"), listOf(lines)).single()

        assertEquals(listOf("Line"), frame.fields.map { it.name })
    }

    private fun parse(
        target: Target,
        frames: List<String>,
    ): List<Frame> {
        val answer = """{"results": {"A": {"frames": [${frames.joinToString()}]}}}"""
        return QueryAnswerParser(listOf(target.copy(loki = LokiOptions(maxLines = 100))))
            .parse(ApiResponse(200, answer))
            .value()
            .frames
    }

    private fun names(frames: List<Frame>) = frames.map { it.fields.last().displayName }

    private fun series(
        app: String,
        number: Int,
    ): String {
        val name = """"{app=\"$app\", job=\"syslog\"}""""
        val value =
            """
            {"name": "Value", "type": "number", "labels": {"app": "$app", "job": "syslog"},
                            "config": {"displayNameFromDS": $name}}
            """.trimIndent()
        return """
            {"schema": {"name": $name, "fields": [{"name": "Time", "type": "time"}, $value]},
                        "data": {"values": [[1000], [$number]]}}
            """.trimIndent()
    }
}
