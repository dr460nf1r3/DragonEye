package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.SharedPanel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TargetParserTest {
    private val parser = TargetParser(Fixtures.names)

    /** Prometheus gives an error for an empty query, and Grafana does not send one. */
    @Test
    fun `drops an empty Prometheus query`() {
        val panel =
            $$"""
            {"targets": [{"refId": "A", "expr": ""}, {"refId": "B", "datasource": {"type": "prometheus", "uid": "x"}},
              {"refId": "C", "datasource": {"type": "loki", "uid": "loki"}}, {"refId": "D", "expr": "up"},
              {"refId": "E", "datasource": {"type": "__expr__", "uid": "__expr__"}, "expression": "$D"},
              {"refId": "F", "datasource": {"uid": "__expr__"}, "type": "classic_conditions", "expr": ""}]}
            """.trimIndent()

        val targets = TargetParser(Fixtures.names).parse(json(panel))

        assertEquals(listOf("C", "D", "E", "F"), targets.map { it.refId })
    }

    @Test
    fun `reads the queries of a panel`() {
        val series = parser.parse(recordedPanel(3))
        val instant = parser.parse(recordedPanel(8)).single()

        assertEquals(listOf("Receive", "Transmit"), series.map { it.refId })
        assertEquals("sum(rate(node_network_receive_bytes_total[\$__rate_interval]))", series.first().expression)
        assertEquals("receive", series.first().legend)
        assertEquals(listOf(false to true, false to true), series.map { it.isInstant to it.isRange })
        assertEquals(true to false, instant.isInstant to instant.isRange)
        assertEquals("table", instant.format)
        assertNull(instant.legend)
    }

    @Test
    fun `an instant query without a range flag is not a range query`() {
        val targets =
            parse(
                """
                {"targets": [{"refId": "A", "expr": "up", "instant": true, "interval": "1m"},
                                {"refId": "B", "expr": "up", "range": false}]}
                """.trimIndent(),
            )

        assertEquals(listOf(true to false, false to true), targets.map { it.isInstant to it.isRange })
        assertEquals(listOf("1m", null), targets.map { it.minStep })
    }

    /** Grafana does the same, because a panel keeps the old source in its queries when its own source changes. */
    @Test
    fun `the source of the panel wins over the source of the query`() {
        val query = """{"refId": "A", "datasource": {"uid": "loki"}, "expr": "x"}, {"refId": "B", "expr": "x"}"""

        assertEquals(
            listOf("prometheus", "prometheus"),
            sources(panelSource = """{"uid": "prometheus"}""", targets = query),
        )
        assertEquals(
            listOf("\${source}", "\${source}"),
            sources(panelSource = $$"""{"uid": "${source}"}""", targets = query),
        )
        assertEquals(listOf("loki", "prometheus"), sources(panelSource = """{"uid": "-- Mixed --"}""", targets = query))
        assertEquals(listOf("loki", "prometheus"), sources(panelSource = "null", targets = query))
    }

    @Test
    fun `an expression keeps its source and the hidden queries that it uses`() {
        val hidden = """{"refId": "A", "expr": "x", "hide": true}"""
        val shown = """{"refId": "B", "expr": "x"}"""
        val expression = """{"refId": "C", "datasource": {"type": "__expr__", "uid": "__expr__"}}"""

        assertEquals(
            listOf("prometheus"),
            sources(panelSource = """{"uid": "prometheus"}""", targets = "$hidden, $shown"),
        )
        assertEquals(
            listOf("prometheus", "prometheus", "__expr__"),
            sources(panelSource = """{"uid": "prometheus"}""", targets = "$hidden, $shown, $expression"),
        )
    }

    @Test
    fun `reads the panel whose result the data source of the dashboard gives`() {
        val query = """{"refId": "A", "panelId": 4, "withTransforms": true}, {"refId": "B", "panelId": 5}"""
        val panel = """{"datasource": {"type": "datasource", "uid": "-- Dashboard --"}, "targets": [$query]}"""

        assertEquals(
            listOf(SharedPanel("4", hasTransformations = true), SharedPanel("5", hasTransformations = false)),
            parse(panel).map { it.shared },
        )
        assertEquals(
            listOf(null),
            parse("""{"targets": [{"refId": "A", "expr": "up", "panelId": 4}]}""").map { it.shared },
        )
    }

    /** An exported dashboard has the name of an input as the UID, and very old ones have a number or a name. */
    @Test
    fun `finds an expression in each form of its data source`() {
        val references =
            listOf(
                $$"""{"type": "__expr__", "uid": "${DS_EXPRESSION}"}""",
                """{"uid": "__expr__"}""",
                """{"uid": "-100"}""",
                "\"Expression\"",
            )

        references.forEach { reference ->
            val query = """{"refId": "A", "datasource": $reference, "expression": "A", "expr": "", "window": "1m"}"""
            val target = parse("""{"datasource": {"uid": "prometheus"}, "targets": [$query]}""").single()

            assertEquals(
                reference,
                listOf("__expr__", "A", "1m"),
                target.run { listOf(sourceUid, expression, resampleWindow) },
            )
        }
    }

    @Test
    fun `gives a query without a reference ID its own ID`() {
        val targets =
            parse(
                """
                {"targets": [{"expr": "up"}, {"refId": "A", "expr": "up"}, {"refId": "A", "expr": "up"},
                                {"refId": "", "expr": "up"}]}
                """.trimIndent(),
            )

        assertEquals("Grafana refuses two queries with the same ID", 4, targets.map { it.refId }.toSet().size)
        assertEquals("A", targets[1].refId)
    }

    /** A user without the right to list the data sources sees only what the dashboard has. */
    @Test
    fun `knows the type of a data source, or that nothing gives it`() {
        val queries =
            listOf(
                "\"Logs\"" to null,
                """{"uid": "logs"}""" to null,
                """{"uid": "logs", "type": "loki"}""" to "loki",
                """{"uid": "traces", "type": "tempo"}""" to "tempo",
            )

        queries.forEach { (source, type) ->
            val panel = json("""{"targets": [{"refId": "A", "datasource": $source, "expr": "x"}]}""")
            val target = TargetParser(DataSourceNames(emptyList())).parse(panel).single()
            assertEquals(source, type, target.sourceType)
        }
        assertEquals("prometheus", parse("""{"targets": [{"refId": "A", "expr": "x"}]}""").single().sourceType)
    }

    private fun sources(
        panelSource: String,
        targets: String,
    ) = parse("""{"datasource": $panelSource, "targets": [$targets]}""").map { it.sourceUid }

    private fun parse(panel: String) = parser.parse(json(panel))
}
