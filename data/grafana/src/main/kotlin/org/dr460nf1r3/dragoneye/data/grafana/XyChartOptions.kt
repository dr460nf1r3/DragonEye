package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matcherOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.PointStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent.Mapping

/** Grafana 10 had the new form of this panel beside the old one. */
internal val XY_CHART_TYPES: Set<String> = setOf("xychart", "xychart2")

private const val MATCHER = "matcher"
private const val FRAME = "frame"
private const val DEFAULT_DASH = 10.0

private val MARKS =
    mapOf(
        "points" to PointStyle.Marks.POINTS,
        "lines" to PointStyle.Marks.LINES,
        "points+lines" to PointStyle.Marks.POINTS_AND_LINES,
    )

private val SHAPES = mapOf("circle" to PointStyle.Shape.CIRCLE, "square" to PointStyle.Shape.SQUARE)

/** The `options` of an XY chart. An entry that finds no field for sure is left out. */
internal fun xyChartOf(options: JsonObject): XyChartContent {
    val mapping = if (options.text("mapping") == "manual") Mapping.MANUAL else Mapping.AUTO
    val entries = options.groups("series").ifEmpty { listOf(JsonObject(emptyMap())) }
    return XyChartContent(
        legend = PanelContentParser.legendOf(options),
        mapping = mapping,
        series = entries.filter { it.isUsable(mapping) }.map(::seriesOf),
    )
}

// The app must not show another series than Grafana because of a matcher that it does not know.
private fun JsonObject.isUsable(mapping: Mapping): Boolean {
    val required = if (mapping == Mapping.MANUAL) setOf(FRAME, "x", "y") else emptySet()
    val isComplete = required.all { MATCHER in group(it) }
    val areFieldsKnown = listOf("x", "y").all { MATCHER !in group(it) || matcher(it) != null }
    return isComplete && areFieldsKnown && (MATCHER !in group(FRAME) || frameIndex() != null)
}

private fun seriesOf(entry: JsonObject) =
    XyChartContent.Series(
        name = entry.group("name").text("fixed"),
        frame = entry.frameIndex(),
        x = entry.matcher("x"),
        y = entry.matcher("y"),
        size = entry.matcher("size"),
        color = entry.matcher("color"),
    )

private fun JsonObject.matcher(field: String): Matcher? = matcherOf(group(field).group(MATCHER))

private fun JsonObject.frameIndex(): Int? {
    val matcher = group(FRAME).group(MATCHER)
    return matcher.whole("options").takeIf { matcher.text("id") == "byIndex" }
}

/** Null if the object `custom` of a field has no option of an XY chart. */
internal fun pointStyle(custom: JsonObject): PointStyle? {
    val size = custom.group("pointSize")
    val style =
        PointStyle(
            marks = MARKS[custom.text("show")],
            shape = SHAPES[custom.text("pointShape")],
            diameter = size.number("fixed"),
            smallest = size.number("min"),
            largest = size.number("max"),
            outlineWidth = custom.number("pointStrokeWidth"),
            line = lineOf(custom.group("lineStyle")),
        )
    return style.takeUnless { it == PointStyle() }
}

private fun lineOf(style: JsonObject): PointStyle.Line? {
    val dashes = (style["dash"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.doubleOrNull }
    return when (style.text("fill")) {
        null -> null
        "solid" -> PointStyle.Line(emptyList())
        else -> PointStyle.Line(dashes.ifEmpty { listOf(DEFAULT_DASH, DEFAULT_DASH) }, style.text("fill") == "dot")
    }
}
