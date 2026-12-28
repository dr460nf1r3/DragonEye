package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Side

private val STEPS = 2..128
private val GAPS = 0..25
private val SIDES = mapOf("le" to Side.UPPER, "ge" to Side.LOWER, "unknown" to Side.MIDDLE)
private val PLACEMENTS = mapOf("hidden" to Placement.HIDDEN, "right" to Placement.RIGHT, "left" to Placement.LEFT)

internal fun heatmapOf(options: JsonObject): HeatmapContent {
    val rows = options.group("rowsFrame")
    val cells = options.group("cellValues")
    val filter = options.group("filterValues")
    val defaults = HeatmapContent()
    return HeatmapContent(
        calculation = if (options.flag("calculate") == true) calculationOf(options.group("calculation")) else null,
        rows =
            HeatmapContent.Rows(
                side = SIDES[rows.text("layout")] ?: Side.AUTO,
                scale = scaleOf(rows.group("yBucketScale")),
                valueName = rows.filledText("value"),
            ),
        axis = axisOf(options.group("yAxis")),
        colors = colorsOf(options.group("color")),
        shown =
            HeatmapContent.Shown(
                above = if ("le" in filter) filter.number("le") else defaults.shown.above,
                below = filter.number("ge"),
                unit = cells.filledText("unit"),
                decimals = cells.whole("decimals"),
            ),
        cellGap = (options.whole("cellGap") ?: defaults.cellGap).coerceIn(GAPS),
        hasLegend = options.group("legend").flag("show") != false,
    )
}

private fun calculationOf(options: JsonObject): HeatmapContent.Calculation {
    val values = options.group("yBuckets")
    return HeatmapContent.Calculation(
        time = bucketsOf(options.group("xBuckets")),
        values = bucketsOf(values),
        scale = scaleOf(values.group("scale")) ?: Scale.Linear,
    )
}

private fun bucketsOf(options: JsonObject) =
    HeatmapContent.Buckets(value = options.filledText("value"), isCount = options.text("mode") == "count")

private fun axisOf(options: JsonObject) =
    HeatmapContent.Axis(
        unit = options.filledText("unit"),
        decimals = options.whole("decimals"),
        min = options.number("min"),
        max = options.number("max"),
        isReversed = options.flag("reverse") == true,
        placement = PLACEMENTS[options.text("axisPlacement")] ?: Placement.AUTO,
    )

private fun colorsOf(options: JsonObject): HeatmapContent.Colors {
    val defaults = HeatmapContent.Colors()
    val isOpacity = options.text("mode") == "opacity"
    return HeatmapContent.Colors(
        scheme = options.filledText("scheme") ?: defaults.scheme,
        fill = if (isOpacity) options.filledText("fill") ?: "dark-orange" else null,
        exponent = (options.number("exponent") ?: defaults.exponent).takeIf { options.text("scale") != "linear" },
        steps = (options.whole("steps") ?: defaults.steps).coerceIn(STEPS),
        min = options.number("min"),
        max = options.number("max"),
        isReversed = options.flag("reverse") == true,
    )
}
