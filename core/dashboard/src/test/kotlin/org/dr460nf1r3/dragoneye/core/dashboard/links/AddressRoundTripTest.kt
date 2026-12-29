package org.dr460nf1r3.dragoneye.core.dashboard.links

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink.Target.Address
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.startSelection
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI_WITH_ALL
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.queryVariable
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.junit.Assert.assertEquals
import org.junit.Test

private const val ALL = "\$__all"

/** An address has only texts. The same text can be a value of one type and a name for all options of another one. */
class AddressRoundTripTest {
    private val text = Variable.Textbox(name = "text", label = null, isHidden = false, saved = chosen("old"))
    private val one = customVariable("one", optionsOf("a", "All"))
    private val many = customVariable("many", optionsOf("a", "b"), MULTI_WITH_ALL)
    private val both = customVariable("both", optionsOf("a", "All"), MULTI_WITH_ALL)
    private val query = queryVariable("query", query = "label_values(job)").copy(choice = MULTI_WITH_ALL)
    private val step =
        Variable.Interval(
            name = "step",
            label = null,
            isHidden = false,
            saved = null,
            options = optionsOf("1m", "5m"),
        )
    private val switch =
        Variable.Switch(
            name = "switch",
            label = null,
            isHidden = false,
            saved = null,
            onValue = "All",
            offValue = "off",
        )
    private val filters =
        Variable.Filters(name = "filters", label = null, isHidden = false, saved = null, sourceUid = "prom")

    @Test
    fun `the value of each type comes back from the address of a link`() =
        runTest {
            val filter = LabelFilter("job", operator = LabelFilter.Operator.EQUAL, values = listOf("All"))
            val choices =
                mapOf(
                    text to listOf(chosen("All"), chosen(ALL), chosen("a|b")),
                    one to listOf(chosen("All"), chosen("a")),
                    many to listOf(VariableValue.All, chosen("a", "b"), chosen()),
                    both to listOf(VariableValue.All, chosen("a", "All")),
                    query to listOf(VariableValue.All, chosen("node")),
                    step to listOf(chosen("5m")),
                    switch to listOf(chosen("All"), chosen("off")),
                    filters to listOf(VariableValue.Filtered(listOf(filter), groups = listOf("All"))),
                )

            choices.forEach { (variable, values) ->
                val found = values.map { EngineBench(this).valueAfterLink(variable, it) }
                assertEquals(variable.name, values.map(::textsOf), found.map(::textsOf))
            }
        }

    private suspend fun EngineBench.valueAfterLink(
        variable: Variable,
        value: VariableValue,
    ): VariableValue {
        source.answer = { Outcome.Success(listOf("app", "node")) }
        val address = Address("/d/other?\${__all_variables}")
        val link = DashboardLink(title = "x", target = address, hasTime = false, hasVariables = false)
        val dashboard = dashboard(variables = listOf(variable)).copy(links = listOf(link))
        val first = resolve(dashboard, VariableSelection(mapOf(variable.name to value)))
        val target = first.links.single().target as OneDashboard
        return resolve(dashboard, dashboard.startSelection(kept = null, link = target.start.selection))
            .variables
            .single()
            .value
    }

    private fun textsOf(value: VariableValue): Any =
        if (value is VariableValue.Chosen) value.options.map(VariableOption::value) else value
}
