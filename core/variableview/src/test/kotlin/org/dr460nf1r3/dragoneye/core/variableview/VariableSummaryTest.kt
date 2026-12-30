package org.dr460nf1r3.dragoneye.core.variableview

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.filterVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.dr460nf1r3.dragoneye.testing.fakes.queryVariable
import org.dr460nf1r3.dragoneye.testing.fakes.switchVariable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val SECTION = SectionKey("hosts")
private val DATA_SOURCE =
    Variable.DataSource(
        name = "source",
        label = null,
        isHidden = false,
        saved = null,
        sourceType = "prometheus",
        regex = null,
        choice = Variable.Choice(isMulti = false, hasAll = false, allValue = null),
    )
private val INTERVAL =
    Variable.Interval(name = "rate", label = null, isHidden = false, saved = null, options = emptyList())

class VariableSummaryTest {
    private val source = resolved(DATA_SOURCE)
    private val rate = resolved(INTERVAL)
    private val custom = customVariable("stage", listOf("live"))
    private val host = resolved(queryVariable(name = "host", query = "label_values(up, host)"))
    private val disk = resolved(queryVariable(name = "disk", query = "label_values(disk)"))

    @Test
    fun `the first query is the main variable`() {
        val summary = checkNotNull(listOf(source, rate, custom, host, disk).summary())

        assertEquals(host, summary.main)
        assertEquals(4, summary.others)
    }

    @Test
    fun `a value of the author goes before a filter, and a filter before a data source`() {
        val filters = filterVariable()

        assertEquals(custom, listOf(source, filters, custom).summary()?.main)
        assertEquals(filters, listOf(source, filters, rate).summary()?.main)
        assertEquals(source, listOf(source, rate).summary()?.main)
    }

    @Test
    fun `a variable of the menu is only the main one without another one`() {
        val inMenu =
            resolved(
                queryVariable(name = "zone", query = "label_values(zone)")
                    .copy(traits = VariableTraits(place = VariableTraits.Place.MENU)),
            )

        assertEquals(rate, listOf(inMenu, rate).summary()?.main)
        assertEquals(inMenu, listOf(inMenu).summary()?.main)
    }

    @Test
    fun `a failed variable is more important than one that loads`() {
        val loading = host.copy(isLoading = true)
        val failed = custom.copy(problem = VariableProblem.Failed(StackError.Unreachable))

        assertEquals(failed, listOf(loading, failed).summary()?.unfinished)
        assertEquals(loading, listOf(custom, loading).summary()?.unfinished)
        assertNull(listOf(custom, host).summary()?.unfinished)
    }

    @Test
    fun `nothing to choose has no summary`() {
        assertNull(emptyList<ResolvedVariable>().summary())
    }

    @Test
    fun `only a single variable with one page opens its options`() {
        val list = VariablePage.Overview(SECTION)

        assertEquals(VariablePage.Value("host", SECTION), pageOf(host))
        assertEquals(list, pageOf(host, disk))
        assertEquals(list, pageOf(switchVariable("debug")))
        assertEquals(list, pageOf(filterVariable()))
        assertEquals(list, firstPage(listOf(host), SECTION, isReadOnly = true))
    }

    private fun pageOf(vararg variables: ResolvedVariable) = firstPage(variables.toList(), SECTION, isReadOnly = false)

    private fun resolved(variable: Variable) =
        ResolvedVariable(variable, options = emptyList(), VariableValue.Chosen(listOf(option(variable.name))))
}
