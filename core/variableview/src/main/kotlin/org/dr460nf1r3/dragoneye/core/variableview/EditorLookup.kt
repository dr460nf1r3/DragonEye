package org.dr460nf1r3.dragoneye.core.variableview

import org.dr460nf1r3.dragoneye.core.dashboard.VariableEditor
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.Suggestions
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Asks the [editor] about the variables of the dashboard that is open. The [view] is null while none is. */
public class EditorLookup(
    private val editor: VariableEditor,
    private val view: () -> DashboardView?,
) : VariableLookup {
    override suspend fun search(
        variable: VariableKey,
        text: String,
    ): Outcome<List<VariableOption>> = asking { editor.search(it, variable, text) }

    override suspend fun labels(variable: VariableKey): Outcome<Suggestions> = asking { editor.labels(it, variable) }

    override suspend fun values(
        variable: VariableKey,
        label: String,
    ): Outcome<Suggestions> = asking { editor.values(it, variable, label) }

    override suspend fun operators(variable: VariableKey): Outcome<List<Operator>> =
        asking { editor.operators(it, variable) }

    private suspend fun <T> asking(question: suspend (DashboardView) -> Outcome<T>): Outcome<T> =
        view()?.let { question(it) } ?: Outcome.Failure(StackError.NotFound)
}
