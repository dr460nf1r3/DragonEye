package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions.Calculation
import org.junit.Assert.assertEquals
import org.junit.Test

class PanelContentParserTest {
    private val defaultLegend = LegendOptions(isVisible = true, isTable = false, calculations = emptyList())

    @Test
    fun `reads the old names of the calculations`() {
        val names = listOf("avg", "current", "total").map(::calculationOf)

        assertEquals(listOf(Calculation.MEAN, Calculation.LAST_NOT_NULL, Calculation.SUM), names)
    }

    @Test
    fun `a panel that Grafana must still convert is not supported`() {
        val converted = """{"type": "stat", "autoMigrateFrom": "singlestat", "format": "s", "thresholds": "50,80"}"""
        val old = """{"type": "gauge", "options": {"fieldOptions": {"calcs": ["mean"], "defaults": {"unit": "s"}}}}"""

        assertEquals(PanelContent.Unsupported("singlestat"), parse(converted))
        assertEquals(PanelContent.Unsupported("gauge (Grafana 6)"), parse(old))
    }

    @Test
    fun `an old gauge shows the thresholds only if they give the colour`() {
        val gauges =
            mapOf(
                """{"options": {"showThresholdMarkers": true}}""" to false,
                """
                {"options": {"showThresholdMarkers": true},
                                    "fieldConfig": {"defaults": {"color": {"mode": "thresholds"}}}}
                """.trimIndent() to true,
                """{"options": {"showThresholdMarkers": true, "shape": "gauge"}}""" to true,
                """{"options": {"showThresholdMarkers": true}, "pluginVersion": "13.4.0"}""" to true,
                """{"options": {}}""" to true,
                """{"options": {"showThresholdMarkers": false}, "pluginVersion": "13.4.0"}""" to false,
            )

        gauges.forEach { (panel, hasMarkers) ->
            val gauge = parse("""{"type": "gauge", """ + panel.drop(1)).cast<PanelContent.Gauge>()
            assertEquals(panel, hasMarkers, gauge.hasThresholdMarkers)
        }
    }

    @Test
    fun `reads the options of each supported panel type`() {
        val expected =
            mapOf(
                2 to
                    PanelContent.TimeSeries(
                        LegendOptions(
                            isVisible = true,
                            isTable = true,
                            calculations = listOf(Calculation.LAST_NOT_NULL, Calculation.MAX),
                        ),
                    ),
                3 to PanelContent.TimeSeries(defaultLegend),
                5 to
                    PanelContent.Stat(
                        reduce = reduceBy(Calculation.LAST_NOT_NULL),
                        orientation = Orientation.AUTO,
                        textMode = PanelContent.Stat.TextMode.AUTO,
                        colorMode = PanelContent.Stat.ColorMode.BACKGROUND,
                        hasSparkline = false,
                    ),
                6 to
                    PanelContent.Gauge(
                        reduce = reduceBy(Calculation.MEAN),
                        orientation = Orientation.AUTO,
                        hasThresholdMarkers = false,
                        hasThresholdLabels = true,
                    ),
                7 to
                    PanelContent.BarGauge(
                        reduce = reduceBy(Calculation.LAST_NOT_NULL),
                        orientation = Orientation.HORIZONTAL,
                        PanelContent.BarGauge.DisplayMode.LCD,
                    ),
                8 to PanelContent.Table(hasHeader = true, listOf(PanelContent.Table.Sort("job", isDescending = false))),
                13 to PanelContent.Unsupported("geomap"),
                15 to
                    PanelContent.StateTimeline(
                        isMergingEqualValues = true,
                        PanelContent.StateTimeline.ValueVisibility.AUTO,
                        defaultLegend,
                    ),
            )

        assertEquals(expected, expected.mapValues { (id, _) -> PanelContentParser.parse(recordedPanel(id)) })
    }

    @Test
    fun `a panel without options has the defaults of Grafana`() {
        val stat =
            PanelContent.Stat(
                reduce = reduceBy(Calculation.LAST_NOT_NULL),
                orientation = Orientation.AUTO,
                textMode = PanelContent.Stat.TextMode.AUTO,
                colorMode = PanelContent.Stat.ColorMode.VALUE,
                hasSparkline = true,
            )

        assertEquals(stat, parse("""{"type": "stat"}"""))
        assertEquals(PanelContent.Text(PanelContent.Text.Format.MARKDOWN, ""), parse("""{"type": "text"}"""))
    }

    /** The last value in place of the real calculation would be a wrong number on the screen. */
    @Test
    fun `a calculation that the app does not have makes the panel unsupported`() {
        val panel = """{"type": "stat", "options": {"reduceOptions": {"calcs": ["delta"]}}}"""

        assertEquals(PanelContent.Unsupported("stat (delta)"), parse(panel))
    }

    @Test
    fun `reads all values and the hidden legend`() {
        val reduce = """{"calcs": [], "values": true, "limit": 5, "fields": "/^job$/"}"""
        val gauge = parse("""{"type": "gauge", "options": {"reduceOptions": $reduce}}""") as PanelContent.Gauge
        val expected =
            ReduceOptions(
                calculation = Calculation.LAST,
                isShowingAllValues = true,
                limit = 5,
                fields = "/^job$/",
            )

        assertEquals(expected, gauge.reduce)
        listOf("""{"showLegend": false}""", """{"displayMode": "hidden"}""").forEach { legend ->
            val graph = parse("""{"type": "timeseries", "options": {"legend": $legend}}""") as PanelContent.TimeSeries
            assertEquals(legend, false, graph.legend.isVisible)
        }
    }

    private fun reduceBy(calculation: Calculation) =
        ReduceOptions(calculation = calculation, isShowingAllValues = false, limit = null, fields = null)

    private fun calculationOf(name: String) =
        parse("""{"type": "stat", "options": {"reduceOptions": {"calcs": ["$name"]}}}""")
            .cast<PanelContent.Stat>()
            .reduce
            .calculation

    private fun parse(panel: String) = PanelContentParser.parse(json(panel))
}
