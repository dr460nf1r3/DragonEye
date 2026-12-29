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

class VariableChipTest {
    private val job = customVariable("job", listOf("node"))
    private val filter = LabelFilter("job", Operator.EQUAL, listOf("node"))

    @Test
    fun `a dashboard with more than four variables starts with the list of all`() {
        val four = List(4) { customVariable("v$it", listOf("a")) }

        assertEquals(four.map(VariableChip::Value), chipsOf(four))
        assertEquals(VariableChip.Overview, chipsOf(four + job).first())
    }

    @Test
    fun `the variables of the menu are behind the last chip`() {
        val inMenu = job.withPlace(VariableTraits.Place.MENU)
        val host = customVariable("host", listOf("web-1"))

        assertEquals(listOf(VariableChip.Value(host), VariableChip.More(listOf(inMenu))), chipsOf(listOf(inMenu, host)))
    }

    @Test
    fun `each filter has a chip before the one that adds a filter`() {
        val filters = filterVariable(filter, hasGroups = true)

        assertEquals(
            listOf(
                VariableChip.Filter(filters, filter),
                VariableChip.NewFilter(filters),
                VariableChip.Groups(filters),
            ),
            chipsOf(listOf(filters)),
        )
    }

    @Test
    fun `the reset is in the list of all variables or in the row`() {
        val many = List(5) { customVariable("v$it", listOf("a")) }

        assertEquals(VariableChip.Reset, chipsOf(listOf(job), isResettable = true).last())
        assertEquals(false, VariableChip.Reset in chipsOf(many, isResettable = true))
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
