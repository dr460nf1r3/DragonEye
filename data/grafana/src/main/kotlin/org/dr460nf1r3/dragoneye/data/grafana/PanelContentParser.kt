package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Text
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions

internal const val LOGS = "logs"

/** Reads the type of a panel and its `options`. An option that is not set has the default of Grafana. */
internal object PanelContentParser {
    private const val OPTIONS = "options"
    private const val TYPE = "type"
    private const val CALCULATIONS = "calcs"
    private const val DEFAULT_ROW_HEIGHT = 0.9

    private val valueVisibilities =
        mapOf("always" to StateTimeline.ValueVisibility.ALWAYS, "never" to StateTimeline.ValueVisibility.NEVER)
    private val valueAlignments =
        mapOf("center" to StateTimeline.ValueAlignment.CENTER, "right" to StateTimeline.ValueAlignment.RIGHT)
    private val cellHeights = mapOf("md" to Table.CellHeight.MEDIUM, "lg" to Table.CellHeight.LARGE)
    private val textFormats = mapOf("html" to Text.Format.HTML, "code" to Text.Format.CODE)

    fun parse(panel: JsonObject): PanelContent {
        val options = panel.group(OPTIONS)
        val oldType = oldTypeOf(panel, options)
        return when (val type = oldType ?: panel.text(TYPE)) {
            "timeseries" -> PanelContent.TimeSeries(legendOf(options))
            "stat" -> reduced(type, options) { statOf(it, options) }
            "gauge" -> reduced(type, options) { gaugeOf(it, panel) }
            "bargauge" -> reduced(type, options) { barGaugeOf(it, options) }
            "table" -> tableOf(options)
            LOGS -> logsOf(options)
            "text" -> textOf(options)
            "state-timeline" -> stateTimelineOf(options)
            else -> PanelContent.Unsupported(type ?: nameWithoutType(panel))
        }
    }

    private fun nameWithoutType(panel: JsonObject) = if ("libraryPanel" in panel) "library panel" else "unknown"

    // The web frontend converts the options of such a panel when it draws it. Without that the panel would show its
    // values without the unit, the thresholds and the calculation that the user set.
    private fun oldTypeOf(
        panel: JsonObject,
        options: JsonObject,
    ): String? {
        val isFromGrafana6 = "fieldOptions" in options || "valueOptions" in options
        return panel.filledText("autoMigrateFrom")
            ?: panel.text(TYPE).takeIf { isFromGrafana6 }?.let { "$it (Grafana 6)" }
    }

    // A panel with a calculation that the app does not have would show a wrong number.
    private fun reduced(
        type: String,
        options: JsonObject,
        content: (ReduceOptions) -> PanelContent,
    ): PanelContent {
        val reduce = options.group("reduceOptions")
        val name = if (CALCULATIONS in reduce) reduce.texts(CALCULATIONS).firstOrNull() ?: "last" else "lastNotNull"
        val calculation = calculationOf(name) ?: return PanelContent.Unsupported("$type ($name)")
        return content(
            ReduceOptions(
                calculation = calculation,
                isShowingAllValues = reduce.flag("values") == true,
                limit = reduce.whole("limit"),
                fields = reduce.filledText("fields"),
            ),
        )
    }

    private fun tableOf(options: JsonObject) =
        Table(
            hasHeader = options.flag("showHeader") != false,
            sort =
                options.groups("sortBy").mapNotNull { sort ->
                    sort.filledText("displayName")?.let { Table.Sort(it, isDescending = sort.flag("desc") == true) }
                },
            cellHeight = cellHeights[options.text("cellHeight")] ?: Table.CellHeight.SMALL,
        )

    private fun logsOf(options: JsonObject) =
        PanelContent.Logs(
            hasTime = options.flag("showTime") == true,
            hasLevel = options.flag("showLevel") != false,
            isWrapped = options.flag("wrapLogMessage") == true,
            isNewestFirst = options.text("sortOrder") != "Ascending",
            hasDetails = options.flag("enableLogDetails") != false,
        )

    private fun textOf(options: JsonObject) =
        Text(
            format = textFormats[options.text("mode")] ?: Text.Format.MARKDOWN,
            content = options.text("content").orEmpty(),
        )

    private fun stateTimelineOf(options: JsonObject) =
        StateTimeline(
            isMergingEqualValues = options.flag("mergeValues") != false,
            valueVisibility = valueVisibilities[options.text("showValue")] ?: StateTimeline.ValueVisibility.AUTO,
            legend = legendOf(options),
            rowHeight =
                (options.number("rowHeight") ?: DEFAULT_ROW_HEIGHT)
                    .coerceIn(minimumValue = 0.0, maximumValue = 1.0),
            valueAlignment = valueAlignments[options.text("alignValue")] ?: StateTimeline.ValueAlignment.LEFT,
        )

    private fun legendOf(options: JsonObject): LegendOptions {
        val legend = options.group("legend")
        val mode = legend.text("displayMode")
        return LegendOptions(
            isVisible = legend.flag("showLegend") != false && mode != "hidden",
            isTable = mode == "table",
            calculations = legend.texts(CALCULATIONS).mapNotNull(::calculationOf),
        )
    }
}
