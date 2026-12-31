package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.ValueMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TableOptionsTest {
    private val panels = PanelParser(Fixtures.names, hasLoki = true)
    private val sum = listOf(Calculation.Standard.SUM)

    @Test
    fun `reads each type of a cell that the app draws`() {
        val expected =
            mapOf(
                """{"type": "auto"}""" to Look.Plain,
                """{"type": "color-text"}""" to Look.ColoredText,
                """{"type": "color-background"}""" to Look.ColoredBackground(isGradient = true),
                """{"type": "color-background", "mode": "basic", "applyToRow": true}""" to
                    Look.ColoredBackground(isWholeRow = true),
                """{"type": "gauge"}""" to Look.Gauge(DisplayMode.GRADIENT, ValueMode.TEXT),
                """{"type": "gauge", "mode": "lcd", "valueDisplayMode": "hidden"}""" to
                    Look.Gauge(DisplayMode.LCD, ValueMode.HIDDEN),
                """{"type": "pill"}""" to Look.Pill,
                """{"type": "sparkline"}""" to Look.Sparkline(),
                """{"type": "sparkline", "hideValue": true}""" to Look.Sparkline(isValueHidden = true),
                """{"type": "data-links"}""" to Look.Links,
                """{"type": "json-view"}""" to Look.Plain,
            )

        assertEquals(expected, expected.mapValues { (options, _) -> cell("""{"cellOptions": $options}""")?.look })
    }

    @Test
    fun `reads the old name of a cell type`() {
        val expected =
            mapOf(
                "color-text" to """{"type": "color-text"}""",
                "color-background" to """{"type": "color-background", "mode": "gradient"}""",
                "color-background-solid" to """{"type": "color-background", "mode": "basic"}""",
                "basic" to """{"type": "gauge", "mode": "basic"}""",
                "gradient-gauge" to """{"type": "gauge", "mode": "gradient"}""",
                "lcd-gauge" to """{"type": "gauge", "mode": "lcd"}""",
            )

        expected.forEach { (name, options) ->
            val look = cell("""{"cellOptions": $options}""")?.look

            assertNotNull(name, look)
            assertEquals(name, look, cell("""{"displayMode": "$name"}""")?.look)
        }
    }

    @Test
    fun `reads the options of a column`() {
        val custom =
            """
            {"align": "center", "width": 200, "minWidth": 80, "hideHeader": true, "wrapText": true,
              "filterable": true,
              "footer": {"reducers": ["sum", "allValues", "p90"]}}
            """.trimIndent()

        val expected =
            CellStyle(
                alignment = CellStyle.Alignment.CENTER,
                width = 200,
                minWidth = 80,
                isHeaderHidden = true,
                isWrapped = true,
                isFilterable = true,
                footer = sum + Calculation.Standard.ALL_VALUES + Calculation.Percentile(percent = 90),
            )
        assertEquals(expected, cell(custom))
        assertEquals(CellStyle(isWrapped = true), cell("""{"cellOptions": {"wrapText": true}}"""))
    }

    @Test
    fun `the old footer of a table is for all columns or for the named ones`() {
        val all = rulesWith("""{"show": true, "reducer": ["sum"], "fields": []}""")
        val rows = rulesWith("""{"show": true, "reducer": ["count"], "countRows": true}""")
        val some = rulesWith("""{"show": true, "reducer": ["sum"], "fields": ["a", "b"]}""")

        assertEquals(sum, all.defaults.cell?.footer)
        assertEquals(listOf(Calculation.Standard.COUNT_ALL), rows.defaults.cell?.footer)
        assertNull(some.defaults.cell?.footer)
        assertEquals(listOf(Matcher.ByName("a"), Matcher.ByName("b")), some.overrides.map { it.matcher })
        assertEquals(setOf(sum), some.overrides.map { it.options.cell?.footer }.toSet())
        assertNull(rulesWith("""{"show": false, "reducer": ["sum"]}""").defaults.cell?.footer)
    }

    private fun cell(custom: String) =
        FieldRulesParser.parse(json("""{"defaults": {"custom": $custom}}""")).defaults.cell

    private fun rulesWith(footer: String): FieldRules =
        panels.parse(json("""{"type": "table", "options": {"footer": $footer}}"""), PanelKey("1")).fields
}
