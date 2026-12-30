package org.dr460nf1r3.dragoneye.core.variableview

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.filterVariable
import org.junit.Assert.assertEquals
import org.junit.Test

class VariableEntryTest {
    private val job = customVariable("job", listOf("node"))
    private val filter = LabelFilter("job", Operator.EQUAL, listOf("node"))

    @Test
    fun `the variables of the menu are at the end`() {
        val inMenu = job.withPlace(VariableTraits.Place.MENU)
        val host = customVariable("host", listOf("web-1"))

        assertEquals(listOf(host, inMenu), listOf(inMenu, host).forUser())
    }

    @Test
    fun `each filter has a row before the one that adds a filter`() {
        val filters = filterVariable(filter, hasGroups = true)

        assertEquals(
            listOf(
                VariableEntry.Filter(filters, filter),
                VariableEntry.NewFilter(filters),
                VariableEntry.Groups(filters),
            ),
            filters.entries(),
        )
    }

    @Test
    fun `filters that cannot change have no row to add one`() {
        val filters = filterVariable(filter)

        assertEquals(listOf(VariableEntry.Filter(filters, filter)), filters.entries(isReadOnly = true))
    }

    @Test
    fun `a constant and a hidden variable are not for the user`() {
        val constant =
            ResolvedVariable(
                Variable.Constant(name = "unit", label = null, isHidden = false, saved = null),
                emptyList(),
                VariableValue.Chosen(emptyList()),
            )
        val hidden = job.copy(variable = (job.variable as Variable.Custom).copy(isHidden = true))

        assertEquals(listOf(job), listOf(constant, hidden, job).forUser())
    }

    private fun ResolvedVariable.withPlace(place: VariableTraits.Place) =
        copy(variable = (variable as Variable.Custom).copy(traits = VariableTraits(place = place)))
}
