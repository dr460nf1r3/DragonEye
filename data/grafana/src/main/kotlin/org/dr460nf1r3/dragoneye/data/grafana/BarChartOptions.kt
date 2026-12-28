package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility

private const val HALF = 0.5
private val ORIENTATIONS = mapOf("horizontal" to Orientation.HORIZONTAL, "vertical" to Orientation.VERTICAL)
private val MODES = mapOf("normal" to Mode.NORMAL, "percent" to Mode.PERCENT)
private val VISIBILITIES = mapOf("always" to ValueVisibility.ALWAYS, "never" to ValueVisibility.NEVER)

internal fun barChartOf(
    legend: LegendOptions,
    options: JsonObject,
): BarChartContent {
    val standard = BarChartContent(legend)
    return BarChartContent(
        legend = legend,
        category = options.filledText("xField"),
        orientation = ORIENTATIONS[options.text("orientation")] ?: standard.orientation,
        stacking = MODES[options.text("stacking")] ?: standard.stacking,
        groupWidth = options.share("groupWidth") ?: standard.groupWidth,
        barWidth = options.share("barWidth") ?: standard.barWidth,
        radius = options.share("barRadius", largest = HALF) ?: standard.radius,
        valueVisibility = VISIBILITIES[options.text("showValue")] ?: standard.valueVisibility,
        colorField = options.filledText("colorByField"),
        longestLabel = options.longestLabel(),
        labelDistance = options.whole("xTickLabelSpacing") ?: standard.labelDistance,
    )
}

private fun JsonObject.share(
    name: String,
    largest: Double = 1.0,
): Double? = number(name)?.coerceIn(minimumValue = 0.0, maximumValue = largest)

// Grafana cuts only labels that have an angle.
private fun JsonObject.longestLabel(): Int? {
    val angle = whole("xTickLabelRotation") ?: 0
    return whole("xTickLabelMaxLength")?.takeIf { angle != 0 && it > 0 }
}
