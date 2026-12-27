package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Text
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions.Calculation

/** Reads the type of a panel and its `options`. An option that is not set has the default of Grafana. */
internal object PanelContentParser {
    private const val OPTIONS = "options"
    private const val TYPE = "type"
    private const val CALCULATIONS = "calcs"

    // Grafana still accepts the names that the old graph had for some calculations.
    private val calculations =
        mapOf(
            "current" to Calculation.LAST_NOT_NULL,
            "avg" to Calculation.MEAN,
            "total" to Calculation.SUM,
            "lastNotNull" to Calculation.LAST_NOT_NULL,
            "last" to Calculation.LAST,
            "mean" to Calculation.MEAN,
            "min" to Calculation.MIN,
            "max" to Calculation.MAX,
            "sum" to Calculation.SUM,
        )
    private val orientations =
        mapOf("horizontal" to Orientation.HORIZONTAL, "vertical" to Orientation.VERTICAL)
    private val textModes =
        mapOf(
            "value" to Stat.TextMode.VALUE,
            "value_and_name" to Stat.TextMode.VALUE_AND_NAME,
            "name" to Stat.TextMode.NAME,
            "none" to Stat.TextMode.NONE,
        )
    private val colorModes =
        mapOf(
            "none" to Stat.ColorMode.NONE,
            "background" to Stat.ColorMode.BACKGROUND,
            "background_solid" to Stat.ColorMode.BACKGROUND,
        )
    private val displayModes =
        mapOf("basic" to BarGauge.DisplayMode.BASIC, "lcd" to BarGauge.DisplayMode.LCD)
    private val valueVisibilities =
        mapOf("always" to StateTimeline.ValueVisibility.ALWAYS, "never" to StateTimeline.ValueVisibility.NEVER)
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
            "text" -> textOf(options)
            "state-timeline" -> stateTimelineOf(options)
            null -> PanelContent.Unsupported(if ("libraryPanel" in panel) "library panel" else "unknown")
            else -> PanelContent.Unsupported(type)
        }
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
        val calculation = calculations[name] ?: return PanelContent.Unsupported("$type ($name)")
        return content(
            ReduceOptions(
                calculation = calculation,
                isShowingAllValues = reduce.flag("values") == true,
                limit = reduce.whole("limit"),
                fields = reduce.filledText("fields"),
            ),
        )
    }

    private fun statOf(
        reduce: ReduceOptions,
        options: JsonObject,
    ) = Stat(
        reduce = reduce,
        orientation = orientationOf(options),
        textMode = textModes[options.text("textMode")] ?: Stat.TextMode.AUTO,
        colorMode = colorModes[options.text("colorMode")] ?: Stat.ColorMode.VALUE,
        hasSparkline = options.text("graphMode") != "none",
    )

    private fun gaugeOf(
        reduce: ReduceOptions,
        panel: JsonObject,
    ) = PanelContent.Gauge(
        reduce = reduce,
        orientation = orientationOf(panel.group(OPTIONS)),
        hasThresholdMarkers = hasThresholdMarkers(panel),
        hasThresholdLabels = panel.group(OPTIONS).flag("showThresholdLabels") == true,
    )

    private fun barGaugeOf(
        reduce: ReduceOptions,
        options: JsonObject,
    ) = BarGauge(
        reduce = reduce,
        orientation = orientationOf(options),
        displayMode = displayModes[options.text("displayMode")] ?: BarGauge.DisplayMode.GRADIENT,
    )

    private fun tableOf(options: JsonObject) =
        Table(
            hasHeader = options.flag("showHeader") != false,
            sort =
                options.groups("sortBy").mapNotNull { sort ->
                    sort.filledText("displayName")?.let { Table.Sort(it, isDescending = sort.flag("desc") == true) }
                },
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
        )

    private fun orientationOf(options: JsonObject) = orientations[options.text("orientation")] ?: Orientation.AUTO

    private fun legendOf(options: JsonObject): LegendOptions {
        val legend = options.group("legend")
        val mode = legend.text("displayMode")
        return LegendOptions(
            isVisible = legend.flag("showLegend") != false && mode != "hidden",
            isTable = mode == "table",
            calculations = legend.texts(CALCULATIONS).mapNotNull(calculations::get),
        )
    }
}
