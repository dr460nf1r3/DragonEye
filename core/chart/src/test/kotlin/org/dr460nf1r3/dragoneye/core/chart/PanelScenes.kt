package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LOAD
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_THRESHOLDS
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_TIMELINE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleBarGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleTimes
import org.dr460nf1r3.dragoneye.core.chart.sample.wave
import org.dr460nf1r3.dragoneye.core.chart.sample.withoutSamples
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Drawing
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.ThresholdStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.ColorMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Text.Format
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported
import org.dr460nf1r3.dragoneye.testing.fakes.sampleLogFrame
import org.dr460nf1r3.dragoneye.testing.fakes.sampleLogs
import java.time.Duration

private val RUNBOOK =
    """
    ## Web servers
    Check the **load balancer** first, then:

    - `systemctl status nginx`
    - the [runbook](https://example.org)

    1. Drain the node
    2. Restart it
    """.trimIndent()

private val GRAPH = PanelContent.TimeSeries(SAMPLE_LEGEND)
private val HOSTS = listOf("web-1", "web-2", "db-1")
private val LOADS =
    sampleData(
        sampleSeries("web-1", wave(middle = 35.0, height = 18.0)),
        sampleSeries("web-2", wave(middle = 60.0, height = 12.0, shift = 2)),
        sampleSeries("db-1", wave(middle = 82.0, height = 10.0, shift = 5)),
    )
private val FREQUENT = Duration.ofMinutes(10)

internal val UNSUPPORTED = PanelContent.Unsupported("acme-map", PanelContent.Unsupported.Reason.EXTERNAL_PLUGIN)
internal val JOB_STATES =
    sampleData(
        states("backup", "idle", "running", "running", "idle", null, "failed", "idle"),
        states("sync", "running", "idle", "idle", "idle", "running", "running", "running"),
    )

/** Each panel type with the data that an operator would see. */
internal val SCENES: Map<String, PanelScene> =
    mapOf(
        "time_series" to PanelScene(samplePanel(GRAPH, SAMPLE_LOAD.copy(graph = thresholdLines())), LOADS),
        "time_series_stacked" to
            PanelScene(
                samplePanel(
                    PanelContent.TimeSeries(
                        SAMPLE_LEGEND
                            .copy(
                                isTable = true,
                                calculations = listOf(Calculation.Standard.MEAN, Calculation.Standard.MAX),
                            ),
                    ),
                    FieldOptions(
                        unit = "bytes",
                        graph =
                            GraphStyle(
                                fillOpacity = 40,
                                interpolation = Interpolation.SMOOTH,
                                stacking = Stacking(Stacking.Mode.NORMAL, "A"),
                            ),
                    ),
                ),
                sampleData(
                    *Array(HOSTS.size) { index ->
                        sampleSeries(HOSTS[index], wave(middle = 3e9 + index * 1e9, height = 7e8, shift = index))
                    },
                ),
            ),
        "time_series_bars_two_axes" to barsAndLine(),
        "time_series_gaps" to
            PanelScene(
                samplePanel(GRAPH, FieldOptions(unit = "reqps", graph = GraphStyle(fillOpacity = 15))),
                sampleData(
                    sampleSeries(
                        "requests",
                        wave(middle = 1200.0, height = 300.0).withoutSamples(40..70, 72..90, 130..140),
                    ),
                    sampleSeries(
                        "errors",
                        wave(middle = 200.0, height = 90.0, shift = 3).map {
                            if (it != null && it < 160) Double.NaN else it
                        },
                    ),
                ),
            ),
        "time_series_one_point" to PanelScene(samplePanel(GRAPH), sampleData(sampleSeries("up", listOf(1.0)))),
        "time_series_many" to
            PanelScene(
                samplePanel(GRAPH, FieldOptions(unit = "s")),
                sampleData(
                    *List(14) { index ->
                        sampleSeries(
                            """http_request_duration{handler="/api/v$index"}""",
                            wave(middle = 0.02 * index, height = 0.01, shift = index),
                        )
                    }.toTypedArray(),
                ),
            ),
        "stat" to PanelScene(samplePanel(sampleStat(), SAMPLE_LOAD), sampleData(LOADS.frames.last())),
        "stat_background" to PanelScene(samplePanel(sampleStat(ColorMode.BACKGROUND), SAMPLE_LOAD), LOADS),
        "gauge" to PanelScene(samplePanel(sampleGauge(hasLabels = true), SAMPLE_LOAD), sampleData(LOADS.frames[1])),
        "gauge_many" to PanelScene(samplePanel(sampleGauge(), SAMPLE_LOAD), LOADS),
        "bar_gauge_basic" to PanelScene(samplePanel(sampleBarGauge(DisplayMode.BASIC), SAMPLE_LOAD), LOADS),
        "bar_gauge_gradient" to PanelScene(samplePanel(sampleBarGauge(DisplayMode.GRADIENT), SAMPLE_LOAD), LOADS),
        "bar_gauge_lcd" to
            PanelScene(samplePanel(sampleBarGauge(DisplayMode.LCD, Orientation.VERTICAL), SAMPLE_LOAD), LOADS),
        "table" to diskTable(),
        "text" to PanelScene(samplePanel(PanelContent.Text(Format.MARKDOWN, RUNBOOK)), sampleData()),
        "state_timeline" to
            PanelScene(
                samplePanel(SAMPLE_TIMELINE),
                JOB_STATES,
            ),
        "state_timeline_thresholds" to
            PanelScene(
                samplePanel(SAMPLE_TIMELINE, SAMPLE_LOAD.copy(color = FieldColor("thresholds", null))),
                LOADS,
            ),
        "unsupported" to PanelScene(samplePanel(UNSUPPORTED), sampleData()),
        "logs" to PanelScene(samplePanel(PanelContent.Logs()), sampleLogs(SAMPLE_RANGE.end)),
        "logs_oldest_first" to
            PanelScene(
                samplePanel(PanelContent.Logs(hasTime = true, isWrapped = true, isNewestFirst = false)),
                sampleLogs(SAMPLE_RANGE.end),
            ),
        "logs_bare" to PanelScene(samplePanel(PanelContent.Logs(hasLevel = false)), sampleLogs(SAMPLE_RANGE.end)),
        "logs_table" to PanelScene(samplePanel(LogsTableContent()), sampleLogFrame(SAMPLE_RANGE.end)),
        "logs_table_wrapped" to
            PanelScene(
                samplePanel(
                    LogsTableContent(columns = listOf("instance", "Line", "detected_level"), isNewestFirst = false),
                    FieldOptions(cell = CellStyle(isWrapped = true)),
                ),
                sampleLogFrame(SAMPLE_RANGE.end),
            ),
        "logs_without_loki" to
            PanelScene(samplePanel(PanelContent.Unsupported("logs", Unsupported.Reason.NO_LOKI)), sampleData()),
        "notices" to
            PanelScene(
                samplePanel(GRAPH),
                LOADS.copy(
                    errors = mapOf("B" to "parse error: unexpected end of input"),
                    unsupportedTransformations = listOf("spatial"),
                ),
            ),
        "empty_time_series" to PanelScene(samplePanel(GRAPH), sampleData()),
        "empty_stat" to PanelScene(samplePanel(sampleStat()), sampleData()),
        "stat_missing_value" to
            PanelScene(samplePanel(sampleStat()), sampleData(sampleSeries("up", listOf(null, null)))),
        "empty_table" to
            PanelScene(samplePanel(PanelContent.Table(hasHeader = true, sort = emptyList())), sampleData()),
    )

private fun thresholdLines() = GraphStyle(lineWidth = 2, thresholds = ThresholdStyle.LINE_AND_AREA)

private fun barsAndLine(): PanelScene {
    val bars =
        FieldRules.Override(
            Matcher.ByName("requests"),
            FieldOptions(
                unit = "short",
                graph = GraphStyle(drawing = Drawing.BARS, fillOpacity = 60, axis = Axis(label = "Requests")),
            ),
        )
    val style = GraphStyle(interpolation = Interpolation.STEP_AFTER, axis = Axis(label = "Latency"))
    return PanelScene(
        samplePanel(GRAPH, FieldOptions(unit = "s", graph = style), overrides = listOf(bars)),
        sampleData(
            sampleSeries("requests", List(18) { 900.0 + it * 731 % 900 }, FREQUENT),
            sampleSeries("latency", List(18) { 0.12 + it * 7 % 5 / 40.0 }, FREQUENT),
        ),
    )
}

internal fun states(
    name: String,
    vararg states: String?,
) = Frame(
    refId = "A",
    name = null,
    fields =
        listOf(sampleTimes(states.size, Duration.ofMinutes(25)), sampleField(name, Column.Texts(states.toList()))),
)

private fun diskTable(): PanelScene {
    val used =
        FieldOptions(
            unit = "percent",
            thresholds = SAMPLE_THRESHOLDS,
            cell = CellStyle(look = Look.ColoredBackground()),
        )
    val free = FieldOptions(unit = "bytes", thresholds = SAMPLE_THRESHOLDS)
    val names = listOf("/", "/boot", "/home", "/srv/media", "/var/lib/prometheus", "/tmp")
    val frame =
        Frame(
            refId = "A",
            name = null,
            fields =
                listOf(
                    sampleField("Mount point", Column.Texts(names)),
                    sampleField("Used", Column.Numbers(listOf(41.0, 22.5, 74.2, 96.1, 63.0, null))),
                    sampleField("Free", Column.Numbers(listOf(5.9e10, 4e8, 1.2e11, 8e9, 3.3e10, 2e9))),
                ),
        )
    return PanelScene(
        samplePanel(
            PanelContent.Table(hasHeader = true, sort = listOf(Sort("Used", isDescending = true))),
            overrides =
                listOf(
                    FieldRules.Override(Matcher.ByName("Used"), used),
                    FieldRules.Override(Matcher.ByName("Free"), free),
                ),
        ),
        sampleData(frame),
    )
}
