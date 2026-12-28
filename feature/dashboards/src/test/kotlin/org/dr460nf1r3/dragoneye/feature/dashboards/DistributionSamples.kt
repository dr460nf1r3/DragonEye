package org.dr460nf1r3.dragoneye.feature.dashboards

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.PanelRow
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import java.time.Duration
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow

private val UP_OR_DOWN =
    listOf("Down" to "red", "Up" to "green", "Slow" to "yellow")
        .mapIndexed { value, (text, color) -> ValueMapping.Exact("$value", ValueMapping.Display(text, color)) }

/** The probes of three services, with a sample each ten minutes. */
internal val CHECKS =
    panel(
        key = "checks",
        title = "Probes",
        grid = GridPosition(x = 0, y = 0, width = 12, height = 8),
        content = StatusHistoryContent(LEGEND),
        options = FieldOptions(mappings = UP_OR_DOWN),
    )

internal val CHECK_RESULT: PanelResult =
    PanelResult(
        PanelState.Ready(
            PanelData(
                listOf(
                    check("website", slow = 4..5, down = 6..7),
                    check("mail", slow = 13..13),
                    check("backup", down = 2..2),
                ),
                errors = emptyMap(),
            ),
            RANGE,
            NOW,
        ),
    )

private val JOBS =
    panel(
        key = "jobs",
        title = "Jobs",
        grid = GridPosition(x = 12, y = 0, width = 12, height = 8),
        content = TIMELINE.copy(rowsPerPage = 2),
        options = FieldOptions(mappings = UP_OR_DOWN),
    )

/** How long the requests of two services took. */
internal val LATENCY =
    panel(
        key = "latency",
        title = "Duration of the requests",
        grid = GridPosition(x = 0, y = 8, width = 12, height = 8),
        content = HistogramContent(LEGEND),
        options = FieldOptions(unit = "ms"),
    )

internal val LATENCY_RESULT: PanelResult =
    PanelResult(
        PanelState.Ready(
            PanelData(
                listOf(durations("shop", middle = 120, spread = 60), durations("search", middle = 180, spread = 45)),
                errors = emptyMap(),
            ),
            RANGE,
            NOW,
        ),
    )

/** How long the requests took over time, from a native histogram of Prometheus. */
internal val REQUESTS =
    panel(
        key = "requests",
        title = "Requests by duration",
        grid = GridPosition(x = 12, y = 8, width = 12, height = 8),
        content = HeatmapContent(axis = HeatmapContent.Axis(unit = "s")),
    )

internal val REQUEST_RESULT: PanelResult =
    PanelResult(PanelState.Ready(PanelData(listOf(nativeHistogram()), errors = emptyMap()), RANGE, NOW))

/** A dashboard with the panels that show how values spread. */
internal val DISTRIBUTIONS: DashboardState.Content =
    WORKING.copy(
        title = "Service quality",
        variables = emptyList(),
        links = emptyList(),
        rows =
            listOf(
                PanelRow(
                    key = "0",
                    title = null,
                    isCollapsed = false,
                    panels = listOf(CHECKS, JOBS, LATENCY, REQUESTS),
                ),
            ),
        results =
            mapOf(
                PanelKey("checks") to CHECK_RESULT,
                PanelKey("jobs") to CHECK_RESULT,
                PanelKey("latency") to LATENCY_RESULT,
                PanelKey("requests") to REQUEST_RESULT,
            ),
    )

private fun check(
    name: String,
    slow: IntRange = IntRange.EMPTY,
    down: IntRange = IntRange.EMPTY,
): Frame {
    val times = List(19) { (RANGE.start + Duration.ofMinutes(it * 10L)).toEpochMilli() }
    val values =
        times.indices.map { index ->
            when (index) {
                in slow -> 2.0
                in down -> 0.0
                else -> 1.0
            }
        }
    return frameOf(name, times, values)
}

private fun frameOf(
    name: String,
    times: List<Long>,
    values: List<Double>,
) = Frame(
    refId = "A",
    name = null,
    fields = listOf(columnOf("Time", Column.Times(times)), columnOf(name, Column.Numbers(values))),
)

// More of the values are near the middle than far from it, and each run has the same ones.
private fun durations(
    name: String,
    middle: Int,
    spread: Int,
): Frame {
    val times = List(400) { (RANGE.start + Duration.ofSeconds(it * 27L)).toEpochMilli() }
    val values =
        times.indices.map { index ->
            middle + spread * listOf(37, 61, 83, 97).sumOf { step -> index * step % 101 / 100.0 - 0.5 }
        }
    return frameOf(name, times, values)
}

// Most requests take about 100 ms, and in the middle of the time they take longer.
private fun nativeHistogram(): Frame {
    val cells =
        (1..36).flatMap { column ->
            val middle = if (column in 14..22) 3 else 0
            (-9..9).map { bucket ->
                val count = 90 * 0.6.pow(abs(bucket - middle)) - column % 3
                Triple(first = column, second = bucket, third = count)
            }
        }
    val shown = cells.filter { (_, _, count) -> count >= 1 }
    val times = shown.map { (column) -> (RANGE.start + Duration.ofMinutes(column * 5L)).toEpochMilli() }
    return Frame(
        refId = "A",
        name = null,
        fields =
            listOf(
                columnOf("xMax", Column.Times(times)),
                columnOf("yMin", Column.Numbers(shown.map { (_, bucket) -> 0.1 * 2.0.pow(bucket / 2.0) })),
                columnOf("yMax", Column.Numbers(shown.map { (_, bucket) -> 0.1 * 2.0.pow((bucket + 1) / 2.0) })),
                columnOf("count", Column.Numbers(shown.map { (_, _, count) -> floor(count) })),
            ),
        type = Frame.Type.HEATMAP_CELLS,
    )
}

private fun columnOf(
    name: String,
    column: Column,
) = Field(name = name, labels = emptyMap(), displayName = null, column = column)
