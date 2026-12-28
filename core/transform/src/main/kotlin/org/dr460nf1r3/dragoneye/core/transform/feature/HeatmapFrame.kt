package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.standard.fieldNamed
import kotlin.math.roundToLong

/**
 * Has a row for each of the [cells], which go up along the vertical axis and then to the next time. The last fields
 * give the options of the axes.
 *
 * Ported from public/app/features/transformers/calculateHeatmap/heatmap.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun heatmapFrame(
    cells: IntArray,
    axes: Pair<BucketAxis, BucketAxis>,
    xField: Field,
    yField: Field,
): Frame {
    val (xAxis, yAxis) = axes
    val height = yAxis.count.toInt()
    val starts = Column.Times(cells.indices.map { xAxis.limitAt(it / height).roundToLong() })
    val limits = Column.Numbers(cells.indices.map { yAxis.limitAt(it % height) })
    val counts = Column.Numbers(cells.map(Int::toDouble))
    val source = Frame(refId = "", name = null, fields = listOf(yField))
    return Frame(
        refId = "",
        name = sourceName(yField, source, listOf(source)),
        fields =
            listOf(
                fieldNamed("xMin", starts, xField.options),
                fieldNamed("yMin", limits, yField.options),
                fieldNamed("Count", counts, FieldOptions(unit = "short")),
            ),
        type = Frame.Type.HEATMAP_CELLS,
    )
}
