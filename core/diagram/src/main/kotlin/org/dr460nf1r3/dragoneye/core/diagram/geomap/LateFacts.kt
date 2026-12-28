package org.dr460nf1r3.dragoneye.core.diagram.geomap

import org.dr460nf1r3.dragoneye.core.chart.mark.ShownField
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneFact

/** The texts of a [row]. Most of 20,000 rows are never visible, so the texts are made at the first look. */
internal class LateFacts(
    private val fields: List<ShownField>,
    private val row: Int,
) : AbstractList<PlaneFact>() {
    private val facts by lazy(LazyThreadSafetyMode.PUBLICATION) {
        fields
            .asSequence()
            .filterNot { it.options.visibility?.isHiddenInTooltip == true }
            .map { PlaneFact(name = it.name, value = it.textAt(row)) }
            .filter { it.value.isNotEmpty() }
            .toList()
    }
    override val size get() = facts.size

    override fun get(index: Int) = facts[index]
}
