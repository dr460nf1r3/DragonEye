package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.fields.calculationOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Text
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions

// Grafana marks them as alpha and does not offer them in its list of types.
private val BROWSER_TYPES = setOf("live", "debug")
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
        val type = panel.text(TYPE)
        return when {
            oldType != null -> {
                PanelContent.Unsupported(oldType, Reason.OLD_OPTIONS)
            }

            type == null -> {
                withoutType(panel)
            }

            else -> {
                drawnTypeOf(type, panel) ?: undrawnTypeOf(type)
                    ?: PanelContent.Unsupported(
                        typeName = type,
                        reason = if (type in BROWSER_TYPES) Reason.BROWSER_ONLY else Reason.EXTERNAL_PLUGIN,
                    )
            }
        }
    }

    private fun drawnTypeOf(
        type: String,
        panel: JsonObject,
    ): PanelContent? {
        val options = panel.group(OPTIONS)
        return when (type) {
            "timeseries" -> PanelContent.TimeSeries(legendOf(options))
            "stat" -> reduced(type, options) { statOf(it, options) }
            "gauge" -> reduced(type, options) { gaugeOf(it, panel) }
            "bargauge" -> reduced(type, options) { barGaugeOf(it, options) }
            "piechart" -> reduced(type, options) { pieChartOf(it, options) }
            "barchart" -> barChartOf(legendOf(options), options)
            "table" -> tableOf(options)
            LOGS -> logsOf(options)
            "text" -> textOf(options)
            "state-timeline" -> stateTimelineOf(options)
            else -> diagramOf(type, options)
        }
    }

    // Grafana puts the model of a library panel into the dashboard, unless it did not find the panel.
    private fun withoutType(panel: JsonObject) =
        if ("libraryPanel" in panel) {
            val name = panel.group("libraryPanel").filledText("name") ?: "library panel"
            PanelContent.Unsupported(name, Reason.NO_LIBRARY_PANEL)
        } else {
            PanelContent.Unsupported("unknown", Reason.EXTERNAL_PLUGIN)
        }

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
        val calculation =
            calculationOf(name) ?: return PanelContent.Unsupported("$type ($name)", Reason.UNKNOWN_CALCULATION)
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
