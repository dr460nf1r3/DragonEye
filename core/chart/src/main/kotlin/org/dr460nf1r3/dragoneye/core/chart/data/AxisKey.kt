package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis

/** Series with the same key share an axis. */
internal data class AxisKey(
    val unit: String?,
    val min: Double?,
    val max: Double?,
    val style: Axis,
    val isPercentStacked: Boolean,
    /** The axis has no label above the first one from here. Null for all labels. */
    val lastLabel: Double? = null,
    /** Each other axis has only the label of its style. */
    val title: AxisName? = style.label?.ifEmpty { null }?.let { AxisName(it, isOwn = false) },
)

/** Ported from buildScaleKey in packages/grafana-ui/src/components/uPlot/internal.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun axisKeyOf(
    options: FieldOptions,
    isPercentStacked: Boolean,
): AxisKey =
    AxisKey(
        unit = options.unit?.ifEmpty { null },
        min = options.min,
        max = options.max,
        style = options.graph?.axis ?: Axis(),
        isPercentStacked = isPercentStacked,
    )
