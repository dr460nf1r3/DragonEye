package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkName
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownField

/** A field whose values are shares of the circle. The options of the panel can have its color in [colors]. */
internal class ArcField(
    val field: ShownField,
    colors: Map<String, String>,
) {
    val color: MarkColor =
        colors.entries
            .firstOrNull { it.key.equals(field.field.name, ignoreCase = true) }
            ?.let { MarkColor.named(it.value) }
            ?: field.ownColor
    val name = MarkName(field.shortName, color)
}
