package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.junit.Assert.assertEquals
import org.junit.Test

private const val SOURCE = """{"type": "loki", "uid": "loki"}"""

class LogsTableOptionsTest {
    @Test
    fun `reads each option of a logs table`() {
        val all = LogsTableContent()
        val expected =
            mapOf(
                "" to all,
                """"displayedFields": ["job", "___LOG_LINE_BODY___"]""" to
                    all.copy(columns = listOf("job", "___LOG_LINE_BODY___")),
                """"sortOrder": "Ascending"""" to all.copy(isNewestFirst = false),
                """"sortOrder": "Descending"""" to all,
                """"enableLogDetails": false""" to all.copy(hasDetails = false),
                """"frameIndex": 2""" to all.copy(frame = 2),
                """"frameIndex": -1""" to all,
                """"showHeader": false, "cellHeight": "lg", "sortBy": [{"displayName": "job", "desc": true}]""" to
                    all.copy(
                        table =
                            Table(
                                hasHeader = false,
                                sort = listOf(Sort("job", isDescending = true)),
                                cellHeight = Table.CellHeight.LARGE,
                            ),
                    ),
            )

        assertEquals(expected, expected.mapValues { (options, _) -> parsed(options).content })
    }

    /** Grafana has the switch in the options of the panel, and the setting of the column wins over it. */
    @Test
    fun `the option for wrapped text applies to all columns without a setting of their own`() {
        val wrap = """"wrapText": true"""
        val column = """{"defaults": {"custom": {"wrapText": false}}}"""

        val panels = listOf(parsed(""), parsed(wrap), parsed(wrap, fields = column))
        val cells = panels.map { panel -> panel.fields.defaults.cell }

        assertEquals(listOf(null, true, false), cells.map { it?.isWrapped })
    }

    /** Loki refuses an instant query for lines. */
    @Test
    fun `a query for the lines is a range query`() {
        val target =
            parsed("", targets = """{"refId": "A", "expr": "{job=\"node\"}", "instant": true}""").targets.single()

        assertEquals(false to true, target.isInstant to target.isRange)
    }

    @Test
    fun `a panel without a Loki data source says why it has no lines`() {
        val refused = listOf(parsed("", source = """{"uid": "prometheus"}"""), parsed("", hasLoki = false))

        val reasons = listOf(Reason.LOG_SOURCE, Reason.NO_LOKI)
        assertEquals(reasons.map { Unsupported("logstable", it) }, refused.map { it.content })
        assertEquals(listOf(emptyList<Target>(), emptyList()), refused.map { it.targets })
    }

    private fun parsed(
        options: String,
        fields: String = "{}",
        source: String = SOURCE,
        targets: String = """{"refId": "A", "expr": "x"}""",
        hasLoki: Boolean = true,
    ): Panel {
        val panel =
            """
            {"type": "logstable", "options": {$options}, "fieldConfig": $fields, "datasource": $source,
            "targets": [$targets]}
            """.trimIndent()
        val names =
            DataSourceNames(listOf(source(uid = "loki", name = "Logs", type = "loki")), variableTypes = emptyMap())
        return PanelParser(names, hasLoki).parse(json(panel), PanelKey("1"))
    }
}
