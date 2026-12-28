package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.GaugeBar
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Gauge
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.TextMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelOptionsTest {
    @Test
    fun `reads each calculation that gives one number`() {
        val names =
            listOf(
                "lastNotNull",
                "last",
                "firstNotNull",
                "first",
                "min",
                "logmin",
                "max",
                "mean",
                "median",
                "variance",
                "stdDev",
                "sum",
                "count",
                "countAll",
                "range",
                "diff",
                "diffperc",
                "delta",
                "step",
                "changeCount",
                "distinctCount",
            )

        assertEquals(Calculation.Standard.entries, names.map(::calculationOf))
        assertEquals(listOf(1, 95, 99).map(Calculation::Percentile), listOf("p1", "p95", "p99").map(::calculationOf))
    }

    @Test
    fun `a calculation that does not give a number makes the panel unsupported`() {
        listOf("allIsZero", "allIsNull", "allValues", "uniqueValues", "p0", "p100", "p5x").forEach { name ->
            assertEquals(PanelContent.Unsupported("stat ($name)", Reason.UNKNOWN_CALCULATION), withCalculation(name))
        }
    }

    @Test
    fun `reads the options of a stat`() {
        val options =
            """
            {"showPercentChange": true, "percentChangeColorMode": "inverted", "justifyMode": "center",
              "wideLayout": false, "colorMode": "background_solid"}
            """.trimIndent()
        val stat = parse<Stat>(type = "stat", options = options)

        assertEquals(Stat.PercentChangeColor.INVERTED, stat.percentChange)
        assertTrue(stat.isCentered)
        assertFalse(stat.hasWideLayout)
        assertEquals(Stat.ColorMode.BACKGROUND_SOLID, stat.colorMode)
        assertEquals(
            listOf(Stat.PercentChangeColor.STANDARD, Stat.PercentChangeColor.SAME_AS_VALUE),
            listOf("standard", "same_as_value").map { mode ->
                parse<Stat>(
                    type = "stat",
                    options = """{"showPercentChange": true, "percentChangeColorMode": "$mode"}""",
                ).percentChange
            },
        )
        assertNull(parse<Stat>(type = "stat", options = """{"percentChangeColorMode": "inverted"}""").percentChange)
        assertTrue(parse<Stat>(type = "stat", options = "{}").hasWideLayout)
    }

    @Test
    fun `reads the options of a gauge`() {
        val options =
            """
            {"shape": "circle", "barWidthFactor": 0.8, "barShape": "rounded", "segmentCount": 20,
              "segmentSpacing": 0.5, "endpointMarker": "glow", "effects": {"gradient": false}, "textMode": "none",
              "neutral": 50, "sparkline": false}
            """.trimIndent()
        val gauge = parse<Gauge>(type = "gauge", options = options)

        val bar =
            GaugeBar(
                widthFactor = 0.8,
                isRounded = true,
                segments = 20,
                segmentSpacing = 0.5,
                endpoint = GaugeBar.Endpoint.GLOW,
                hasGradient = false,
            )
        assertEquals(bar, gauge.bar)
        assertTrue(gauge.isCircle)
        assertEquals(TextMode.NONE, gauge.textMode)
        assertEquals(50.0, gauge.neutral)
        assertFalse(gauge.hasSparkline)
    }

    /** Grafana 13 gave the gauge new effects, and a panel from an older version does not get them. */
    @Test
    fun `only a new gauge has a sparkline and a gradient by default`() {
        val new = parse<Gauge>(type = "gauge", options = """{"shape": "gauge"}""")
        val old = parse<Gauge>(type = "gauge", options = "{}")

        assertEquals(true to GaugeBar(), new.hasSparkline to new.bar)
        assertEquals(false to GaugeBar(hasGradient = false), old.hasSparkline to old.bar)
        assertFalse(new.isCircle)
    }

    @Test
    fun `reads the options of a bar gauge`() {
        val options =
            """{"valueMode": "hidden", "namePlacement": "left", "showUnfilled": false, "textMode": "name"}"""
        val gauge = parse<BarGauge>(type = "bargauge", options = options)

        assertEquals(BarGauge.ValueMode.HIDDEN to BarGauge.NamePlacement.LEFT, gauge.valueMode to gauge.namePlacement)
        assertFalse(gauge.hasUnfilledArea)
        assertEquals(TextMode.NAME, gauge.textMode)
        val default = parse<BarGauge>(type = "bargauge", options = """{"valueMode": "text", "namePlacement": "top"}""")
        assertEquals(BarGauge.ValueMode.TEXT to BarGauge.NamePlacement.TOP, default.valueMode to default.namePlacement)
        assertTrue(default.hasUnfilledArea)
    }

    @Test
    fun `reads the options of a table and a state timeline`() {
        val heights =
            listOf("sm", "md", "lg", "auto").map {
                parse<Table>(type = "table", options = """{"cellHeight": "$it"}""").cellHeight
            }
        val expected =
            listOf(Table.CellHeight.SMALL, Table.CellHeight.MEDIUM, Table.CellHeight.LARGE, Table.CellHeight.SMALL)
        assertEquals(expected, heights)

        val timeline =
            parse<StateTimeline>(type = "state-timeline", options = """{"rowHeight": 0.5, "alignValue": "center"}""")
        assertEquals(0.5 to StateTimeline.ValueAlignment.CENTER, timeline.rowHeight to timeline.valueAlignment)
        val wrong =
            parse<StateTimeline>(type = "state-timeline", options = """{"rowHeight": 7, "alignValue": "right"}""")
        assertEquals(1.0 to StateTimeline.ValueAlignment.RIGHT, wrong.rowHeight to wrong.valueAlignment)
    }

    private inline fun <reified T : PanelContent> parse(
        type: String,
        options: String,
    ): T = PanelContentParser.parse(json("""{"type": "$type", "options": $options}""")).cast()

    private fun calculationOf(name: String) = withCalculation(name).cast<Stat>().reduce.calculation

    private fun withCalculation(name: String) =
        PanelContentParser.parse(json("""{"type": "stat", "options": {"reduceOptions": {"calcs": ["$name"]}}}"""))
}
