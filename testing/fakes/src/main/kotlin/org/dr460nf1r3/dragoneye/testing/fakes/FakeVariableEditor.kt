package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.VariableEditor
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** The test sets what the data source has. */
class FakeVariableEditor : VariableEditor {
    var options: (text: String) -> Outcome<List<VariableOption>> = { Outcome.Success(emptyList()) }
    var labels: Outcome<List<String>> = Outcome.Success(emptyList())
    var values: Outcome<List<String>> = Outcome.Success(emptyList())
    var operators = listOf(Operator.EQUAL, Operator.NOT_EQUAL, Operator.ONE_OF)

    /** The variable and the label or the text of each question. */
    val questions = mutableListOf<Pair<VariableKey, String>>()

    override suspend fun search(
        view: DashboardView,
        variable: VariableKey,
        text: String,
    ): Outcome<List<VariableOption>> {
        questions += variable to text
        return options(text)
    }

    override suspend fun labels(
        view: DashboardView,
        variable: VariableKey,
    ): Outcome<List<String>> = labels

    override suspend fun values(
        view: DashboardView,
        variable: VariableKey,
        label: String,
    ): Outcome<List<String>> {
        questions += variable to label
        return values
    }

    override suspend fun operators(
        view: DashboardView,
        variable: VariableKey,
    ): Outcome<List<Operator>> = Outcome.Success(operators)
}
