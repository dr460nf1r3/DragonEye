package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.selectionText
import org.dr460nf1r3.dragoneye.core.variableview.forUser

/** The values by the name of the variable. They are not in the language of the phone, unlike the ones of the button. */
internal fun List<ResolvedVariable>.shownValues(): Map<String, String> =
    forUser().associate { it.variable.name to it.value.text() }

private fun VariableValue.text(): String =
    when (this) {
        VariableValue.All -> "All"
        is VariableValue.Chosen -> options.selectionText()
        is VariableValue.Filtered -> (filters.map { it.text() } + groups.map { "by $it" }).joinToString()
    }

private fun LabelFilter.text() = "$label ${operator.sign.removeSuffix("|")} ${values.joinToString(" | ")}"
