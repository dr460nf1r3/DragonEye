package org.dr460nf1r3.dragoneye.core.variableview

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.Suggestions
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** What a sheet asks the data source of a variable while the user edits its value. */
public interface VariableLookup {
    public suspend fun search(
        variable: VariableKey,
        text: String,
    ): Outcome<List<VariableOption>>

    public suspend fun labels(variable: VariableKey): Outcome<Suggestions>

    public suspend fun values(
        variable: VariableKey,
        label: String,
    ): Outcome<Suggestions>

    public suspend fun operators(variable: VariableKey): Outcome<List<Operator>>

    /** For a screen that has no data source, as a preview. */
    public object None : VariableLookup {
        override suspend fun search(
            variable: VariableKey,
            text: String,
        ): Outcome<List<VariableOption>> = Outcome.Success(emptyList())

        override suspend fun labels(variable: VariableKey): Outcome<Suggestions> =
            Outcome.Success(Suggestions(emptyList()))

        override suspend fun values(
            variable: VariableKey,
            label: String,
        ): Outcome<Suggestions> = Outcome.Success(Suggestions(emptyList()))

        override suspend fun operators(variable: VariableKey): Outcome<List<Operator>> = Outcome.Success(emptyList())
    }
}
