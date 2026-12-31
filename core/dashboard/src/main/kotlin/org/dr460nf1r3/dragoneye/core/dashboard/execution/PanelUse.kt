package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.PageAddress
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.namesIn
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.texts
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.names
import org.dr460nf1r3.dragoneye.core.dashboard.variables.withInnerNames

/** The variables whose value changes the result of the panel. All filters count, also the ones of another source. */
internal fun Panel.usedNames(variables: List<ResolvedVariable>): Set<String> {
    val texts =
        sentTargets.flatMap { listOf(it.expression, it.sourceUid, it.legend, it.minStep, it.resampleWindow) } +
            listOf(query.minInterval, query.relativeTime, query.timeShift) +
            foreignTexts() + content.queryTexts()
    val names = texts.filterNotNull().flatMapTo(mutableSetOf(), ::namesIn)
    val filters = variables.filter { it.variable is Variable.Filters }.map { it.variable.name }
    val isWholeAddress = names.any { it in PageAddress.NAMES }
    val conditional = conditions?.names().orEmpty()
    return if (isWholeAddress || (content as? DashboardListContent)?.hasVariables == true) {
        variables.mapTo(mutableSetOf()) { it.variable.name }
    } else {
        variables.map { it.variable }.withInnerNames(names + filters + listOfNotNull(repeat) + conditional)
    }
}

private fun Panel.foreignTexts(): Sequence<String> =
    sentTargets.asSequence().filter { it.isForeign }.flatMap { it.model.texts() } +
        transformations.asSequence().flatMap { step -> listOfNotNull(step.options, step.filter) }.flatMap { it.texts() }

private fun PanelContent.queryTexts(): List<String> =
    (this as? AlertListContent)?.run { listOf(name, matchers) }
        ?: (this as? DashboardListContent)?.run { tags + query }
        ?: (this as? AnnotationListContent)?.tags.orEmpty()
