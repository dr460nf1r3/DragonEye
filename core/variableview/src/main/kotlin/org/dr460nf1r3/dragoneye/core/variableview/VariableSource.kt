package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey

/** The variables of the dashboard and the ones of its visible sections. */
@Immutable
public data class VariableSource(
    val dashboard: List<ResolvedVariable>,
    val sections: Map<SectionKey, List<ResolvedVariable>>,
    /** True if a value is not the one of the dashboard in Grafana. */
    val isChanged: Boolean,
)

internal fun VariableSource.variablesIn(section: SectionKey?): List<ResolvedVariable> =
    if (section == null) dashboard else sections[section].orEmpty()

/** False for a page of a variable or a section that another value removed. */
internal fun VariableSource.has(page: VariablePage): Boolean {
    val variables = variablesIn(page.section)
    val name = (page as? VariablePage.OfVariable)?.name
    return if (name == null) variables.isNotEmpty() else variables.any { it.variable.name == name }
}
