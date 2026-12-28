package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Transform

/** The bars of one field, one for each category. The [axis] is the place of the axis in the model. */
internal class BarSeries(
    val field: PanelField,
    val axis: Int,
    private val rows: CategoryRows,
) {
    private val values = (field.field.column as Column.Numbers).values
    private val direction = if (field.options.graph?.transform == Transform.NEGATIVE_Y) -1 else 1
    val style: SeriesStyle = field.options.graph.toSeriesStyle()

    /** Null for a value that has no bar. */
    fun valueAt(category: Int): Double? = rowOf(category)?.let(values::get)

    /** The row of the frame that has the value. */
    fun rowOf(category: Int): Int? =
        rows.rowOf(field.frame, category).takeIf { values.getOrNull(it)?.isFinite() == true }

    /** The end of the bar, which can be on the other side of zero. */
    fun heightAt(category: Int): Double? = valueAt(category)?.let { it * direction }
}
