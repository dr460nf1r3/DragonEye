package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LOAD
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_TIMELINE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import java.time.Duration

internal val HISTORY = StatusHistoryContent(SAMPLE_LEGEND)
private val QUARTER: Duration = Duration.ofMinutes(15)
private val CHECK_TEXTS =
    listOf(
        ValueMapping.Exact("0", ValueMapping.Display(text = "Down", color = "red")),
        ValueMapping.Exact("1", ValueMapping.Display(text = "Up", color = "green")),
        ValueMapping.Exact("2", ValueMapping.Display(text = "Slow", color = "yellow")),
    )

/** Three checks each quarter of an hour, as the exporter for probes has them. */
internal val CHECKS =
    PanelScene(
        samplePanel(HISTORY, FieldOptions(mappings = CHECK_TEXTS), title = "Checks"),
        sampleData(
            check(name = "web", values = "1112200111111"),
            check(name = "mail", values = "111111--11211"),
            check(name = "backup", values = "1101111111100"),
        ),
    )

internal val TIMELINE_SCENES: Map<String, PanelScene> =
    mapOf(
        "status_history" to CHECKS,
        "status_history_thresholds" to
            loads(SAMPLE_LOAD.copy(color = FieldColor("thresholds", null)), HISTORY.copy(columnWidth = 1.0)),
        "status_history_ramp" to
            loads(
                SAMPLE_LOAD.copy(
                    color = FieldColor("continuous-YlRd", null),
                    graph = GraphStyle(axis = GraphStyle.Axis(placement = GraphStyle.Axis.Placement.HIDDEN)),
                ),
                HISTORY.copy(rowHeight = 0.6),
            ),
        "state_timeline_pages" to
            PanelScene(
                samplePanel(
                    SAMPLE_TIMELINE.copy(rowsPerPage = 1),
                    FieldOptions(graph = GraphStyle(lineWidth = 2, fillOpacity = 20)),
                ),
                JOB_STATES,
            ),
    )

private fun check(
    name: String,
    values: String,
) = sampleSeries(name, values.map { it.digitToIntOrNull()?.toDouble() }, QUARTER)

private fun loads(
    options: FieldOptions,
    content: StatusHistoryContent,
) = PanelScene(
    samplePanel(content, options),
    sampleData(
        sampleSeries("web-1", List(13) { 40.0 + it * 23 % 57 }, QUARTER),
        sampleSeries("db-1", List(13) { 55.0 + it * 31 % 44 }, QUARTER),
    ),
)
