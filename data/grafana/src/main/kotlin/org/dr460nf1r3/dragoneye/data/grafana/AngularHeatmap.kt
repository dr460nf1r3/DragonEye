package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Side

private const val INTERPOLATION = "interpolate"
private const val STEPS = 128
private const val DEFAULT_GAP = 2
private val SIDES = mapOf("lower" to Side.UPPER, "upper" to Side.LOWER, "middle" to Side.MIDDLE)

/**
 * The options of a heatmap from Grafana 8 or before, which are in the [panel] itself.
 * Ported from public/app/plugins/panel/heatmap/migrations.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun angularHeatmapOf(panel: JsonObject): HeatmapContent {
    val axis = panel.group("yAxis")
    val gap = panel.group("cards").whole("cardPadding") ?: DEFAULT_GAP
    return HeatmapContent(
        calculation = if (panel.text("dataFormat") == "tsbuckets") null else angularCalculationOf(panel, axis),
        rows = HeatmapContent.Rows(side = SIDES[panel.text("yBucketBound")] ?: Side.AUTO),
        axis =
            HeatmapContent.Axis(
                unit = axis.filledText("format"),
                decimals = axis.whole("decimals"),
                min = axis.number("min"),
                max = axis.number("max"),
                isReversed = panel.flag("reverseYBuckets") == true,
                placement = if (axis.flag("show") == false) Placement.HIDDEN else Placement.LEFT,
            ),
        colors = angularColorsOf(panel.group("color")),
        shown = HeatmapContent.Shown(decimals = panel.whole("tooltipDecimals")),
        cellGap = if (gap == 0) 1 else gap,
        hasLegend = panel.group("legend").flag("show") == true,
    )
}

// The number of the vertical buckets counts only together with a number of the horizontal ones, as in Grafana.
private fun angularCalculationOf(
    panel: JsonObject,
    axis: JsonObject,
): HeatmapContent.Calculation {
    val base = axis.whole("logBase") ?: 1
    val time = bucketsOf(size = panel.bucketText("xBucketSize"), count = panel.bucketText("xBucketNumber"))
    val count = panel.bucketText("yBucketNumber").takeIf { time.isCount || panel.bucketText("xBucketNumber") != null }
    return if (base > 1) {
        HeatmapContent.Calculation(
            time = time,
            values = HeatmapContent.Buckets(value = axis.bucketText("splitFactor"), isCount = true),
            scale = Scale.Logarithmic(base),
        )
    } else {
        HeatmapContent.Calculation(time, bucketsOf(size = panel.bucketText("yBucketSize"), count = count))
    }
}

private fun bucketsOf(
    size: String?,
    count: String?,
) = HeatmapContent.Buckets(value = size ?: count, isCount = size == null && count != null)

private fun JsonObject.bucketText(name: String): String? = filledText(name)?.takeUnless { it.toDoubleOrNull() == 0.0 }

// Limits that are the wrong way round were how such a panel turned its colours around.
private fun angularColorsOf(color: JsonObject): HeatmapContent.Colors {
    val defaults = HeatmapContent.Colors()
    val limits = listOf(color.number("min"), color.number("max"))
    val (min, max) = limits
    val isReversed = min != null && max != null && min > max
    val (low, high) = if (isReversed) limits.asReversed() else limits
    return HeatmapContent.Colors(
        scheme = color.filledText("colorScheme")?.removePrefix(INTERPOLATION) ?: defaults.scheme,
        fill = if (color.text("mode") == "opacity") color.filledText("cardColor") ?: "dark-orange" else null,
        steps = STEPS,
        min = low,
        max = high,
        isReversed = isReversed,
    )
}
