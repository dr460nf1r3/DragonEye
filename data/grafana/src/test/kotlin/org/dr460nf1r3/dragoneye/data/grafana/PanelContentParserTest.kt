package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.GaugeBar
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.junit.Assert.assertEquals
import org.junit.Test

class PanelContentParserTest {
    private val defaultLegend = LegendOptions(isVisible = true, isTable = false, calculations = emptyList())

    @Test
    fun `reads the old names of the calculations`() {
        val names = listOf("avg", "current", "total").map(::calculationOf)

        assertEquals(
            listOf(Calculation.Standard.MEAN, Calculation.Standard.LAST_NOT_NULL, Calculation.Standard.SUM),
            names,
        )
    }

    @Test
    fun `a panel that Grafana must still convert is not supported`() {
        val converted = """{"type": "stat", "autoMigrateFrom": "singlestat", "format": "s", "thresholds": "50,80"}"""
        val old = """{"type": "gauge", "options": {"fieldOptions": {"calcs": ["mean"], "defaults": {"unit": "s"}}}}"""

        assertEquals(PanelContent.Unsupported("singlestat", Reason.OLD_OPTIONS), parse(converted))
        assertEquals(PanelContent.Unsupported("gauge (Grafana 6)", Reason.OLD_OPTIONS), parse(old))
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
                            calculations = listOf(Calculation.Standard.LAST_NOT_NULL, Calculation.Standard.MAX),
                        ),
                    ),
                3 to PanelContent.TimeSeries(defaultLegend),
                5 to
                    PanelContent.Stat(
                        reduce = reduceBy(Calculation.Standard.LAST_NOT_NULL),
                        orientation = Orientation.AUTO,
                        textMode = PanelContent.TextMode.AUTO,
                        colorMode = PanelContent.Stat.ColorMode.BACKGROUND,
                        hasSparkline = false,
                    ),
                6 to
                    PanelContent.Gauge(
                        reduce = reduceBy(Calculation.Standard.MEAN),
                        orientation = Orientation.AUTO,
                        hasThresholdMarkers = false,
                        hasThresholdLabels = true,
                        bar = GaugeBar(hasGradient = false),
                    ),
                7 to
                    PanelContent.BarGauge(
                        reduce = reduceBy(Calculation.Standard.LAST_NOT_NULL),
                        orientation = Orientation.HORIZONTAL,
                        PanelContent.BarGauge.DisplayMode.LCD,
                    ),
                8 to PanelContent.Table(hasHeader = true, listOf(PanelContent.Table.Sort("job", isDescending = false))),
                13 to PanelContent.Unsupported("acme-map", Reason.EXTERNAL_PLUGIN),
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
                reduce = reduceBy(Calculation.Standard.LAST_NOT_NULL),
                orientation = Orientation.AUTO,
                textMode = PanelContent.TextMode.AUTO,
                colorMode = PanelContent.Stat.ColorMode.VALUE,
                hasSparkline = true,
            )

        assertEquals(stat, parse("""{"type": "stat"}"""))
        assertEquals(PanelContent.Text(PanelContent.Text.Format.MARKDOWN, ""), parse("""{"type": "text"}"""))
    }

    @Test
    fun `reads all values and the hidden legend`() {
        val reduce = """{"calcs": [], "values": true, "limit": 5, "fields": "/^job$/"}"""
        val gauge = parse("""{"type": "gauge", "options": {"reduceOptions": $reduce}}""") as PanelContent.Gauge
        val expected =
            ReduceOptions(
                calculation = Calculation.Standard.LAST,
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

    /** The names are the ones of the files `public/app/plugins/panel/<name>/plugin.json` of Grafana 13.4.0. */
    @Test
    fun `knows each type of the core of Grafana`() {
        val charts =
            listOf(
                "heatmap",
                "histogram",
                "status-history",
                "piechart",
                "barchart",
                "trend",
                "xychart",
                "candlestick",
            )
        val lists = listOf("alertlist", "dashlist", "annolist", "news", "logs", "logstable")
        val diagrams = listOf("nodeGraph", "geomap", "canvas", "flamegraph", "traces")

        val contents = (charts + lists + diagrams).associateWith { parse("""{"type": "$it"}""") }

        assertEquals(charts, contents.filterValues { it is PanelContent.Plot }.keys.toList())
        assertEquals(lists, contents.filterValues { it is PanelContent.Listing }.keys.toList())
        assertEquals(diagrams, contents.filterValues { it is PanelContent.Diagram }.keys.toList())
        val undrawn = contents - setOf("nodeGraph", "canvas", "geomap", "flamegraph")
        undrawn.forEach { (type, content) -> assertEquals(type, content.cast<PanelContent.Tile>().typeName) }
    }

    @Test
    fun `a flame graph can have only its graph`() {
        val options = listOf("""{}""", """{"showFlameGraphOnly": false}""", """{"showFlameGraphOnly": true}""")

        assertEquals(
            listOf(false, false, true).map(::FlameGraphContent),
            options.map { parse("""{"type": "flamegraph", "options": $it}""") },
        )
    }

    @Test
    fun `says why it has no drawing for a type`() {
        val panels =
            mapOf(
                """{"type": "live"}""" to PanelContent.Unsupported("live", Reason.BROWSER_ONLY),
                """{"type": "debug"}""" to PanelContent.Unsupported("debug", Reason.BROWSER_ONLY),
                """{"type": "acme-map"}""" to PanelContent.Unsupported("acme-map", Reason.EXTERNAL_PLUGIN),
                """{"libraryPanel": {"uid": "a"}}""" to
                    PanelContent.Unsupported("library panel", Reason.NO_LIBRARY_PANEL),
                """{}""" to PanelContent.Unsupported("unknown", Reason.EXTERNAL_PLUGIN),
            )

        assertEquals(panels, panels.mapValues { (panel, _) -> parse(panel) })
    }
}
