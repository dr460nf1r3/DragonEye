package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle

private const val DEFAULT_LOGARITHM_BASE = 2

private val DRAWINGS =
    mapOf(
        "line" to GraphStyle.Drawing.LINE,
        "bars" to GraphStyle.Drawing.BARS,
        "points" to GraphStyle.Drawing.POINTS,
    )

private val INTERPOLATIONS =
    mapOf(
        "linear" to GraphStyle.Interpolation.LINEAR,
        "smooth" to GraphStyle.Interpolation.SMOOTH,
        "stepBefore" to GraphStyle.Interpolation.STEP_BEFORE,
        "stepAfter" to GraphStyle.Interpolation.STEP_AFTER,
    )

private val POINTS =
    mapOf(
        "auto" to GraphStyle.Points.AUTO,
        "always" to GraphStyle.Points.ALWAYS,
        "never" to GraphStyle.Points.NEVER,
    )

private val STACKING =
    mapOf(
        "none" to GraphStyle.Stacking.Mode.NONE,
        "normal" to GraphStyle.Stacking.Mode.NORMAL,
        "percent" to GraphStyle.Stacking.Mode.PERCENT,
    )

private val PLACEMENTS =
    mapOf(
        "auto" to GraphStyle.Axis.Placement.AUTO,
        "left" to GraphStyle.Axis.Placement.LEFT,
        "right" to GraphStyle.Axis.Placement.RIGHT,
        "hidden" to GraphStyle.Axis.Placement.HIDDEN,
    )

private val THRESHOLD_STYLES =
    mapOf(
        "off" to GraphStyle.ThresholdStyle.OFF,
        "line" to GraphStyle.ThresholdStyle.LINE,
        "dashed" to GraphStyle.ThresholdStyle.LINE,
        "area" to GraphStyle.ThresholdStyle.AREA,
        "line+area" to GraphStyle.ThresholdStyle.LINE_AND_AREA,
        "dashed+area" to GraphStyle.ThresholdStyle.LINE_AND_AREA,
    )

/** Null if the object `custom` of a field has no option of a graph. */
internal fun graphStyle(custom: JsonObject): GraphStyle? {
    val stacking = custom.group("stacking")
    val style =
        GraphStyle(
            drawing = DRAWINGS[custom.text("drawStyle")],
            interpolation = INTERPOLATIONS[custom.text("lineInterpolation")],
            lineWidth = custom.whole("lineWidth"),
            fillOpacity = custom.whole("fillOpacity"),
            points = POINTS[custom.text("showPoints")],
            gaps = gapsOf(custom),
            stacking = STACKING[stacking.text("mode")]?.let { GraphStyle.Stacking(it, stacking.filledText("group")) },
            axis = axisOf(custom),
            thresholds = THRESHOLD_STYLES[custom.group("thresholdsStyle").text("mode")],
        )
    return style.takeUnless { it == GraphStyle() }
}

private fun gapsOf(custom: JsonObject): GraphStyle.Gaps? {
    val limit = custom.number("spanNulls")
    if (limit != null) return GraphStyle.Gaps.ConnectedBelow(limit.toLong())
    return custom.flag("spanNulls")?.let { if (it) GraphStyle.Gaps.Connected else GraphStyle.Gaps.Open }
}

private fun axisOf(custom: JsonObject): GraphStyle.Axis? {
    val scale = custom.group("scaleDistribution")
    val isLogarithmic = scale.text("type") in setOf("log", "symlog")
    val axis =
        GraphStyle.Axis(
            placement = PLACEMENTS[custom.text("axisPlacement")],
            label = custom.filledText("axisLabel"),
            softMin = custom.number("axisSoftMin"),
            softMax = custom.number("axisSoftMax"),
            logarithmBase = if (isLogarithmic) scale.whole("log") ?: DEFAULT_LOGARITHM_BASE else null,
        )
    return axis.takeUnless { it == GraphStyle.Axis() }
}
