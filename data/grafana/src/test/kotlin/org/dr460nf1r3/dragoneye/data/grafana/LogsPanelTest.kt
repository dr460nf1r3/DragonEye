package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LogsPanelTest {
    @Test
    fun `a panel without options has the defaults of Grafana`() {
        val expected =
            PanelContent.Logs(
                hasTime = false,
                hasLevel = true,
                isWrapped = false,
                isNewestFirst = true,
                hasDetails = true,
            )

        assertEquals(expected, logs().content)
    }

    @Test
    fun `reads each option that changes what the user sees`() {
        val expected =
            mapOf(
                """{"showTime": true}""" to PanelContent.Logs(hasTime = true),
                """{"showLevel": false}""" to PanelContent.Logs(hasLevel = false),
                """{"wrapLogMessage": true}""" to PanelContent.Logs(isWrapped = true),
                """{"sortOrder": "Ascending"}""" to PanelContent.Logs(isNewestFirst = false),
                """{"sortOrder": "Descending"}""" to PanelContent.Logs(isNewestFirst = true),
                """{"enableLogDetails": false}""" to PanelContent.Logs(hasDetails = false),
            )

        assertEquals(expected, expected.mapValues { (options, _) -> logs(options = options).content })
    }

    @Test
    fun `reads the queries of a panel`() {
        val queries =
            """
            {"refId": "A", "expr": "{job=\"node\"}", "legendFormat": "x", "step": "10s", "interval": "5m"},
            {"refId": "B", "expr": "{job=\"mysql\"}", "maxLines": 40, "hide": false},
            {"refId": "C", "expr": "{job=\"redis\"}", "hide": true}
            """.trimIndent()

        val (first, second) = logs(targets = queries).targets

        assertEquals(
            listOf("loki", "{job=\"node\"}", "x", "10s"),
            first.run { listOf(sourceUid, expression, legend, minStep) },
        )
        assertEquals(LokiOptions(maxLines = 1_000), first.loki)
        assertEquals(listOf("B", LokiOptions(maxLines = 40)), second.run { listOf(refId, loki) })
    }

    // Ported from src/datasource.test.ts of the Loki plugin 13.2.5 of Grafana (AGPL-3.0-only).
    @Test
    fun `the data source has the number of lines for a query without one`() {
        val expected = mapOf("null" to 40, "80" to 80, "0" to 0)

        assertEquals(
            expected,
            expected.mapValues { (lines, _) ->
                val query = """{"refId": "A", "expr": "x", "maxLines": $lines}"""
                logs(source = """{"uid": "limited"}""", targets = query)
                    .targets
                    .single()
                    .loki
                    ?.maxLines
            },
        )
    }

    /** Loki refuses an instant query for lines, and Grafana sends a range query too. */
    @Test
    fun `a query for lines is never instant`() {
        val queries =
            listOf(
                """"instant": true""",
                """"queryType": "instant"""",
                """"queryType": "stream"""",
                """"range": true""",
            )

        queries.forEach { option ->
            val target = logs(targets = """{"refId": "A", "expr": "x", $option}""").targets.single()
            assertEquals(option, false to true, target.isInstant to target.isRange)
        }
    }

    @Test
    fun `another panel keeps an instant query of Loki`() {
        val types =
            mapOf(
                """"instant": true""" to true,
                """"queryType": "instant"""" to true,
                """"instant": true, "queryType": "range"""" to false,
                """"instant": false""" to false,
            )

        types.forEach { (option, isInstant) ->
            val target = panel(type = "stat", targets = """{"refId": "A", "expr": "x", $option}""").targets.single()
            assertEquals(option, isInstant to !isInstant, target.isInstant to target.isRange)
            assertEquals(LokiOptions(maxLines = 1_000), target.loki)
        }
    }

    /** Grafana does not read it for Loki, and the app would draw another table. */
    @Test
    fun `the format from another data source has no effect`() {
        val query = """{"refId": "A", "expr": "x", "instant": true, "format": "table"}"""

        assertEquals("time_series", panel(type = "table", targets = query).targets.single().format)
    }

    @Test
    fun `a query of another data source has no options of Loki`() {
        val target =
            panel(source = """{"uid": "prometheus"}""", targets = """{"refId": "A", "expr": "x"}""").targets.single()

        assertNull(target.loki)
    }

    /** The user can choose the data source, and the list does not show each one to each user. */
    @Test
    fun `the type in a reference or in a variable says that the data source is Loki`() {
        val query = """{"refId": "A", "expr": "x"}"""
        val sources =
            listOf(
                $$"""{"type": "loki", "uid": "${source}"}""",
                """{"type": "loki", "uid": "hidden"}""",
                $$"""{"uid": "${logs}"}""",
                $$"""{"uid": "$logs"}""",
                "\"[[logs]]\"",
            )

        sources.forEach { source ->
            assertEquals(source, PanelContent.Logs(), logs(source = source, targets = query).content)
            val mixed = """{"refId": "A", "expr": "x", "datasource": $source}"""
            assertEquals(
                source,
                PanelContent.Logs(),
                logs(source = """{"uid": "-- Mixed --"}""", targets = mixed).content,
            )
        }
    }

    /** The panel would show no lines, so the app also sends no query. */
    @Test
    fun `a panel with a data source that is not Loki is not supported`() {
        val prometheus = """{"refId": "A", "expr": "up", "datasource": {"uid": "prometheus"}}"""
        val loki = """{"refId": "B", "expr": "x", "datasource": {"uid": "loki"}}"""
        val sources =
            mapOf(
                """{"type": "elasticsearch", "uid": "elastic"}""" to loki,
                """{"uid": "-- Mixed --"}""" to "$prometheus, $loki",
                """{"uid": "-- Mixed --"}""" to
                    """$loki, {"refId": "C", "datasource": {"uid": "__expr__"}, "expression": "B"}""",
            )

        sources.forEach { (source, targets) ->
            val panel = logs(source = source, targets = targets)
            assertEquals(source, Unsupported("logs", Reason.LOG_SOURCE), panel.content)
            assertEquals(source, emptyList<Target>(), panel.targets)
        }
    }

    /** The panel shows what the other one has, and that panel knows its source. */
    @Test
    fun `a panel can show the lines of another panel`() {
        val shared = """{"refId": "A", "panelId": 4, "datasource": {"uid": "-- Dashboard --"}}"""

        assertEquals(PanelContent.Logs(), logs(source = """{"uid": "-- Mixed --"}""", targets = shared).content)
    }

    @Test
    fun `a profile without Loki does not show lines`() {
        val panel = logs(hasLoki = false)

        assertEquals(Unsupported("logs", Reason.NO_LOKI), panel.content)
        assertEquals(emptyList<Target>(), panel.targets)
        assertEquals(
            "Another data source is the first reason",
            Unsupported("logs", Reason.LOG_SOURCE),
            logs(source = """{"uid": "prometheus"}""", hasLoki = false).content,
        )
    }

    private fun logs(
        options: String = "{}",
        source: String = """{"type": "loki", "uid": "loki"}""",
        targets: String = """{"refId": "A", "expr": "x"}""",
        hasLoki: Boolean = true,
    ) = panel(type = "logs", options = options, source = source, targets = targets, hasLoki = hasLoki)

    private fun panel(
        type: String = "table",
        options: String = "{}",
        source: String = """{"uid": "loki"}""",
        targets: String,
        hasLoki: Boolean = true,
    ): Panel {
        val panel = """{"type": "$type", "options": $options, "datasource": $source, "targets": [$targets]}"""
        return PanelParser(NAMES, hasLoki).parse(json(panel), PanelKey("1"))
    }

    private companion object {
        val NAMES =
            DataSourceNames(
                listOf(
                    source(uid = "prometheus", name = "Prometheus", type = "prometheus", isDefault = true),
                    source(uid = "loki", name = "Logs", type = "loki"),
                    source(uid = "limited", name = "Few logs", type = "loki").copy(maxLines = 40),
                ),
                variableTypes = mapOf("logs" to "loki"),
            )
    }
}
