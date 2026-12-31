package org.dr460nf1r3.dragoneye.surface.widget

import android.content.Context
import org.dr460nf1r3.dragoneye.core.chart.ChartPicture
import org.dr460nf1r3.dragoneye.core.chart.picture
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.surface.R
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

private val STEP = Duration.ofMinutes(5)
private val LOADS =
    mapOf(
        "web-1" to listOf(31, 35, 33, 41, 52, 58, 55, 49, 44, 46, 43, 38, 42.0),
        "web-2" to listOf(18, 17, 21, 24, 23, 29, 35, 33, 28, 26, 25, 22, 24.0),
    ).mapValues { (_, values) -> values.map(Number::toDouble) }

/** The chart that the list of widgets shows. */
internal fun sampleChart(
    context: Context,
    now: Instant,
): ChartPicture {
    val count = LOADS.values.first().size
    val times = List(count) { now - STEP.multipliedBy(count - 1L - it) }
    val frames = LOADS.map { (name, values) -> frameOf(name, times.map(Instant::toEpochMilli), values) }
    val reading =
        PanelReading(
            panel = panelOf(context.getString(R.string.surface_sample_panel)),
            data = PanelData(frames, errors = emptyMap()),
            zone = ZoneId.systemDefault(),
            range = TimeRange(start = times.first(), end = now),
        )
    return (reading.picture() as Outcome.Success).value
}

internal fun frameOf(
    name: String,
    times: List<Long>,
    values: List<Double?>,
): Frame {
    val columns = mapOf("Time" to Column.Times(times), name to Column.Numbers(values))
    return Frame(
        refId = name,
        name = null,
        fields =
            columns.map { (field, column) ->
                Field(name = field, labels = emptyMap(), displayName = null, column = column)
            },
    )
}

private fun panelOf(title: String) =
    Panel(
        key = PanelKey(title),
        title = title,
        description = null,
        grid = GridPosition(x = 0, y = 0, width = 1, height = 1),
        targets = emptyList(),
        query = QueryOptions(maxDataPoints = null, minInterval = null, relativeTime = null, timeShift = null),
        fields = FieldRules(FieldOptions(unit = "percent"), overrides = emptyList()),
        repeat = null,
        scope = VariableSelection(),
        content = PanelContent.TimeSeries(LegendOptions(isVisible = true, isTable = false, calculations = emptyList())),
    )
