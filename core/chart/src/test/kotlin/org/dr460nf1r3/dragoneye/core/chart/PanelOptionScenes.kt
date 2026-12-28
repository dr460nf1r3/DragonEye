package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LOAD
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_THRESHOLDS
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_TIMELINE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleBarGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.chart.sample.wave
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GaugeBar
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.TextMode

private val WEB = sampleSeries("web-1", wave(middle = 60.0, height = 25.0))
private val PAIR = sampleData(WEB, sampleSeries("db-1", wave(middle = 82.0, height = 10.0, shift = 5)))

/** The options that change how a panel looks, each in a panel that an operator could have. */
internal val OPTION_SCENES: Map<String, PanelScene> =
    mapOf(
        "stat_percent_change" to
            PanelScene(
                samplePanel(
                    sampleStat().copy(percentChange = Stat.PercentChangeColor.INVERTED, isCentered = true),
                    SAMPLE_LOAD,
                ),
                sampleData(WEB),
            ),
        "stat_solid_stacked" to
            PanelScene(
                samplePanel(
                    sampleStat(Stat.ColorMode.BACKGROUND_SOLID, PanelContent.Orientation.HORIZONTAL)
                        .copy(hasWideLayout = false, percentChange = Stat.PercentChangeColor.STANDARD),
                    SAMPLE_LOAD,
                ),
                PAIR,
            ),
        "gauge_circle" to
            PanelScene(
                samplePanel(
                    sampleGauge().copy(
                        isCircle = true,
                        hasSparkline = true,
                        bar = GaugeBar(widthFactor = 0.7, isRounded = true, endpoint = GaugeBar.Endpoint.GLOW),
                    ),
                    SAMPLE_LOAD,
                ),
                PAIR,
            ),
        "gauge_segments" to
            PanelScene(
                samplePanel(
                    sampleGauge().copy(
                        bar = GaugeBar(widthFactor = 0.9, segments = 30),
                        textMode = TextMode.VALUE_AND_NAME,
                    ),
                    SAMPLE_LOAD,
                ),
                sampleData(WEB),
            ),
        "gauge_neutral" to
            PanelScene(
                samplePanel(sampleGauge().copy(neutral = 50.0, bar = GaugeBar(hasGradient = false)), SAMPLE_LOAD),
                PAIR,
            ),
        "bar_gauge_names_left" to
            PanelScene(
                samplePanel(
                    sampleBarGauge(DisplayMode.GRADIENT)
                        .copy(namePlacement = BarGauge.NamePlacement.LEFT, hasUnfilledArea = false),
                    SAMPLE_LOAD,
                ),
                PAIR,
            ),
        "bar_gauge_text_only" to
            PanelScene(
                samplePanel(
                    sampleBarGauge(DisplayMode.BASIC, PanelContent.Orientation.VERTICAL)
                        .copy(namePlacement = BarGauge.NamePlacement.HIDDEN, valueMode = BarGauge.ValueMode.TEXT),
                    SAMPLE_LOAD,
                ),
                PAIR,
            ),
        "state_timeline_centered" to
            PanelScene(
                samplePanel(
                    SAMPLE_TIMELINE.copy(rowHeight = 0.5, valueAlignment = StateTimeline.ValueAlignment.CENTER),
                    SAMPLE_LOAD,
                ),
                JOB_STATES,
            ),
        "time_series_symlog" to
            PanelScene(
                samplePanel(
                    PanelContent.TimeSeries(SAMPLE_LEGEND),
                    FieldOptions(
                        graph =
                            GraphStyle(
                                fillOpacity = 20,
                                axis = Axis(scale = Scale.SymmetricLogarithmic(base = 10, linearThreshold = 1.0)),
                            ),
                    ),
                    overrides = listOf(received()),
                ),
                sampleData(
                    sampleSeries("sent", wave(middle = 500.0, height = 380.0)),
                    sampleSeries("received", wave(middle = 90.0, height = 40.0, shift = 2)),
                ),
            ),
        "table_cells" to tableCells(),
        "bar_gauge_ramp" to rampBars(),
        "table_ramp" to rampTable(),
    )

private fun received() =
    FieldRules.Override(
        FieldRules.Matcher.ByName("received"),
        FieldOptions(graph = GraphStyle(transform = GraphStyle.Transform.NEGATIVE_Y)),
    )

private fun tableCells(): PanelScene {
    val frame =
        Frame(
            refId = "A",
            name = null,
            fields =
                listOf(
                    sampleField("Host", Column.Texts(listOf("web-1", "web-2", "db-1"))),
                    sampleField("Tags", Column.Texts(listOf("prod,web", "test,web", "prod,db"))),
                    sampleField("Load", Column.Numbers(listOf(41.0, 74.0, 96.0))),
                    sampleField("Memory", Column.Numbers(listOf(50.0, 95.0, 71.0))),
                ),
        )
    val styles =
        mapOf(
            "Tags" to CellStyle(look = Look.Pill),
            "Load" to
                CellStyle(
                    look = Look.Gauge(DisplayMode.GRADIENT, BarGauge.ValueMode.TEXT),
                    footer = listOf(Standard.MEAN),
                ),
            "Memory" to CellStyle(look = Look.ColoredBackground(isGradient = true), footer = listOf(Standard.MEAN)),
        )
    return PanelScene(
        samplePanel(
            PanelContent.Table(hasHeader = true, sort = emptyList(), cellHeight = Table.CellHeight.LARGE),
            FieldOptions(unit = "percent", min = 0.0, max = 100.0, thresholds = SAMPLE_THRESHOLDS),
            overrides =
                styles.map { (name, style) ->
                    FieldRules.Override(FieldRules.Matcher.ByName(name), FieldOptions(cell = style))
                },
        ),
        sampleData(frame),
    )
}

private fun rampBars(): PanelScene {
    val series =
        listOf(20.0, 45.0, 95.0).mapIndexed { index, value ->
            sampleSeries("web-${index + 1}", wave(middle = value, height = 0.0))
        }
    val options = SAMPLE_LOAD.copy(color = FieldColor("continuous-GrYlRd", fixed = null))
    return PanelScene(samplePanel(sampleBarGauge(DisplayMode.GRADIENT), options), sampleData(*series.toTypedArray()))
}

private fun rampTable(): PanelScene {
    val numbers = Column.Numbers(listOf(0.0, 25.0, 50.0, 75.0, 100.0))
    val looks =
        mapOf(
            "Blue" to (Look.ColoredBackground() to "continuous-blues"),
            "Middle" to (Look.ColoredBackground() to "continuous-BlYlRd"),
            "Text" to (Look.ColoredText to "continuous-YlRd"),
            "Bar" to (Look.Gauge(DisplayMode.BASIC, BarGauge.ValueMode.COLOR) to "continuous-viridis"),
        )
    val overrides =
        looks.map { (name, style) ->
            val (look, color) = style
            FieldRules.Override(
                FieldRules.Matcher.ByName(name),
                FieldOptions(cell = CellStyle(look = look), color = FieldColor(color, fixed = null)),
            )
        }
    val panel = samplePanel(Table(hasHeader = true, sort = emptyList()), FieldOptions(min = 0.0, max = 100.0))
    return PanelScene(
        panel.copy(fields = panel.fields.copy(overrides = overrides)),
        sampleData(Frame(refId = "A", name = null, fields = looks.keys.map { sampleField(it, numbers) })),
    )
}
