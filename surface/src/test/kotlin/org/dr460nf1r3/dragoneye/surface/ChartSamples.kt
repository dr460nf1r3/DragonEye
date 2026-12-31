package org.dr460nf1r3.dragoneye.surface

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.surface.widget.frameOf
import java.time.Duration
import java.time.ZoneOffset
import kotlin.math.sin

internal val HOME_CHART = WidgetChoice.Chart(HOME.id, dashboard = "nodes", panel = PanelKey("7"))

internal val TIME_SERIES =
    PanelContent.TimeSeries(LegendOptions(isVisible = true, isTable = false, calculations = emptyList()))

private const val SAMPLES = 60
private val PERIOD: Duration = Duration.ofHours(1)
private val LIMIT =
    Thresholds(Thresholds.Mode.ABSOLUTE, listOf(Thresholds.Step(null, "green"), Thresholds.Step(80.0, "red")))

/** One hour of each of the [lines], which end near their number. */
internal fun chartOf(
    vararg lines: Pair<String, Double>,
    title: String = "CPU load",
    unit: String = "percent",
): PanelReading {
    val times = List(SAMPLES) { NOW - PERIOD + PERIOD.dividedBy(SAMPLES - 1L).multipliedBy(it.toLong()) }
    val frames =
        lines.mapIndexed { index, (name, last) ->
            val values =
                times.indices.map { at -> last * (1 + 0.2 * sin((at - times.lastIndex) / (4.0 + index))) }
            frameOf(name, times.map { it.toEpochMilli() }, values)
        }
    val graph = GraphStyle(thresholds = GraphStyle.ThresholdStyle.LINE)
    val options = FieldOptions(unit = unit, thresholds = LIMIT, graph = graph)
    return PanelReading(
        panel = panelOf("7", title, TIME_SERIES).copy(fields = FieldRules(options, overrides = emptyList())),
        data = PanelData(frames, errors = emptyMap()),
        zone = ZoneOffset.UTC,
        range = TimeRange(start = NOW - PERIOD, end = NOW),
    )
}
