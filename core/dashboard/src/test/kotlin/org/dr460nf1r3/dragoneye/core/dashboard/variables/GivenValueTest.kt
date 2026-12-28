package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.startSelection
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

/** A link can have a value that the variable does not offer, for example a host that is down. */
class GivenValueTest {
    private val job = queryVariable("job", query = "label_values(job)")

    @Test
    fun `keeps a value that is not an option and uses it in the other queries`() =
        runTest {
            val host = queryVariable("host", query = "label_values(up{job=\"\$job\"}, host)")
            val visit = Visit(this, job, host)

            assertEquals(chosen("gone"), visit.show(selecting("job" to chosen("gone"))))
            assertEquals(
                "label_values(up{job=\"gone\"}, host)",
                visit.bench.source.queries
                    .last(),
            )
        }

    @Test
    fun `keeps each value of a list, and one value for a variable without a list`() =
        runTest {
            val given = selecting("job" to chosen("node", "gone"))

            assertEquals(chosen("node", "gone"), Visit(this, job.copy(choice = MULTI_WITH_ALL)).show(given))
            assertEquals(chosen("node"), Visit(this, job).show(given))
        }

    @Test
    fun `an empty selection of a link stays empty`() =
        runTest {
            val given = selecting("job" to chosen())
            val text = Variable.Textbox(name = "job", label = null, isHidden = false, saved = chosen("a"))

            assertEquals(chosen(), Visit(this, job.copy(choice = MULTI_WITH_ALL)).show(given))
            assertEquals(chosen(), Visit(this, text).show(given))
        }

    @Test
    fun `the custom value of All means All`() =
        runTest {
            val variable = job.copy(choice = MULTI_WITH_ALL.copy(allValue = ".+"))

            assertEquals(VariableValue.All, Visit(this, variable).show(selecting("job" to chosen(".+"))))
        }

    /** Only the type of the variable tells if `All` is a name for all options. */
    @Test
    fun `the text All in a link means All only for a variable that has it`() =
        runTest {
            val text = Variable.Textbox(name = "job", label = null, isHidden = false, saved = null)
            val plain = customVariable("job", optionsOf("a", "All"))

            assertEquals(chosen("All"), Visit(this, text).follow(chosen("All")))
            assertEquals(chosen(ALL), Visit(this, text).follow(chosen(ALL)))
            assertEquals(chosen(ALL), Visit(this, text).follow(VariableValue.All))
            assertEquals(chosen("All"), Visit(this, plain).follow(chosen("All")))
            assertEquals(chosen("a"), Visit(this, plain).follow(chosen(ALL)))
        }

    @Test
    fun `All in a link also counts if the options cannot load`() =
        runTest {
            val visit = Visit(this, job.copy(choice = MULTI_WITH_ALL))
            visit.bench.source.answer = { BROKEN }

            assertEquals(VariableValue.All, visit.follow(chosen("All")))
        }

    @Test
    fun `an option All that the user selected survives a refresh that fails`() =
        runTest {
            val visit = Visit(this, job.copy(choice = MULTI_WITH_ALL, hasTimeRefresh = true))
            val good = Outcome.Success(listOf("All", "a"))
            visit.bench.source.answer = { good }
            val given = selecting("job" to chosen("All"))
            assertEquals(chosen("All"), visit.show(given))

            visit.bench.source.answer = { BROKEN }
            assertEquals(chosen("All"), visit.show(given, YESTERDAY))

            visit.bench.source.answer = { good }
            assertEquals(chosen("All"), visit.show(given))
        }

    /** Grafana had a variable of its own for the groups, and links from that time still have its name. */
    @Test
    fun `an old link gives the labels of the groups`() =
        runTest {
            val saved = LabelFilter("job", operator = LabelFilter.Operator.EQUAL, values = listOf("node"))
            val variable =
                Variable.Filters(
                    name = "filters",
                    label = null,
                    isHidden = false,
                    saved = VariableValue.Filtered(listOf(saved)),
                    sourceUid = "prometheus",
                    hasGroups = true,
                    oldGroupName = "by",
                )
            val visit = Visit(this, variable)
            val groups = selecting("by" to chosen("env", "zone"))

            assertEquals(VariableValue.Filtered(emptyList(), groups = listOf("env", "zone")), visit.show(groups))
            val both = selecting("by" to chosen("env"), variable.name to chosen("job|=|node", "zone|groupBy"))
            assertEquals(VariableValue.Filtered(listOf(saved), groups = listOf("zone", "env")), visit.show(both))
            val changed = VariableValue.Filtered(listOf(saved))
            val edited = selecting("by" to chosen("env"), variable.name to changed)
            assertEquals("The choice of the user wins", changed, visit.show(edited))
        }

    @Test
    fun `a saved value that is not an option is not kept`() =
        runTest {
            val saved = job.copy(saved = chosen("gone"))

            assertEquals(chosen("app"), Visit(this, saved).show(VariableSelection()))
        }

    @Test
    fun `another time keeps the value until the options load again`() =
        runTest {
            val given = selecting("job" to chosen("gone"))
            val fixed = Visit(this, job)
            val refreshed = Visit(this, job.copy(hasTimeRefresh = true))

            listOf(fixed, refreshed).forEach { assertEquals(chosen("gone"), it.show(given)) }
            assertEquals(chosen("gone"), fixed.show(given, YESTERDAY))
            assertEquals(chosen("app"), refreshed.show(given, YESTERDAY))
        }

    @Test
    fun `a value that was replaced does not come back`() =
        runTest {
            val host = queryVariable("host", query = "label_values(up{job=\"\$job\"}, job)")
            val visit = Visit(this, host, job)
            val given = selecting("host" to chosen("gone"))
            visit.show(given)
            val other = VariableSelection(given.values + ("job" to chosen("node")))

            assertEquals(chosen("app"), visit.show(other))
            assertEquals(chosen("app"), visit.show(other, YESTERDAY))
        }

    @Test
    fun `a link to the open dashboard gives such a value too`() =
        runTest {
            val visit = Visit(this, job)
            visit.show(VariableSelection())

            assertEquals(chosen("gone"), visit.show(selecting("job" to chosen("gone"))))
        }

    /** One dashboard on the screen. Each query offers the same two jobs. */
    private class Visit(
        test: TestScope,
        vararg variables: Variable,
    ) {
        val bench = EngineBench(test).apply { source.answer = { Outcome.Success(listOf("app", "node")) } }
        private val dashboard = dashboard(variables = variables.toList())
        private var earlier: EarlierResolution? = null

        /** The value of the first variable after a link with a [value] for `job` opens the dashboard. */
        suspend fun follow(value: VariableValue): VariableValue {
            val link = selecting("job" to value).copy(fromLink = setOf("job"))
            return show(dashboard.startSelection(kept = null, link = link))
        }

        /** The value of the first variable. */
        suspend fun show(
            selection: VariableSelection,
            window: TimeWindow = LAST_HOUR,
        ): VariableValue {
            val resolved =
                bench.resolve(dashboard = dashboard, selection = selection, window = window, earlier = earlier)
            earlier = EarlierResolution(resolved, selection, window)
            return resolved.variables.first().value
        }
    }

    private companion object {
        const val ALL = "\$__all"
        val BROKEN = Outcome.Failure(StackError.QueryFailed("broken"))
        val YESTERDAY = TimeWindow(from = "now-1d/d", to = "now-1d/d")
    }
}
