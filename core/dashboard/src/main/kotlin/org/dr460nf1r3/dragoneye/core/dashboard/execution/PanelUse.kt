package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.PageAddress
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.namesIn
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.names
import org.dr460nf1r3.dragoneye.core.dashboard.variables.withInnerNames

/** The variables whose value changes the queries of the panel. All filters count, also the ones of another source. */
internal fun Panel.usedNames(variables: List<ResolvedVariable>): Set<String> {
    val texts =
        sentTargets.flatMap { listOf(it.expression, it.sourceUid, it.legend, it.minStep, it.resampleWindow) } +
            listOf(query.minInterval, query.relativeTime, query.timeShift)
    val names = texts.filterNotNull().flatMapTo(mutableSetOf(), ::namesIn)
    val filters = variables.filter { it.variable is Variable.Filters }.map { it.variable.name }
    val isWholeAddress = names.any { it in PageAddress.NAMES }
    val conditional = conditions?.names().orEmpty()
    return if (isWholeAddress) {
        variables.mapTo(mutableSetOf()) { it.variable.name }
    } else {
        variables.map { it.variable }.withInnerNames(names + filters + listOfNotNull(repeat) + conditional)
    }
}
