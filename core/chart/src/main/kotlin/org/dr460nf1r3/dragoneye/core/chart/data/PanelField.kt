package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.FieldDisplay
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/**
 * A column of the result with everything that the dashboard says about it. The [index] tells it from the others. It is
 * only equal to itself, because a comparison of two columns would read all of their values.
 */
internal data class PanelField(
    val field: Field,
    val frame: Frame,
    val name: String,
    val index: Int,
    val display: FieldDisplay,
    /** All fields of the [frame], also this one. A link can have their values. */
    val ofFrame: () -> List<PanelField> = ::emptyList,
) {
    override fun equals(other: Any?): Boolean = this === other

    override fun hashCode(): Int = System.identityHashCode(this)
}

internal val PanelField.options: FieldOptions get() = display.options

internal val PanelField.range: Bounds get() = display.range

internal val PanelField.isHidden: Boolean get() = options.visibility?.isHidden == true

internal val PanelField.isHiddenInTooltip: Boolean get() = options.visibility?.isHiddenInTooltip == true
