package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.asLinked
import org.dr460nf1r3.dragoneye.core.dashboard.model.select
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

private val REFUSED = StackError.LinkedValueRefused(setOf("job"))

/** Another person can write a link, so its values must not change what a query asks. */
class LinkedValueTest {
    private val typed = Variable.Textbox(name = "job", label = null, isHidden = false, saved = null)
    private val offered = customVariable("job", optionsOf("node", "a\"b"), MULTI_WITH_ALL)

    @Test
    fun `a value that only the link has does not get into a query without an escape`() =
        runTest {
            val link = selecting("job" to chosen("x\"} or up{job=\"y"))

            assertEquals(REFUSED, EngineBench(this).answer(typed, "up{job=\"\${job:raw}\"}", link.asLinked()))
            assertEquals(REFUSED, EngineBench(this).answer(typed, "up{job=~\"\${job:regex}\"}", link.asLinked()))
            assertEquals(REFUSED, EngineBench(this).answer(offered, "up{job=\"[[job:raw]]\"}", link.asLinked()))
            assertEquals(
                REFUSED,
                EngineBench(this).answer(typed, "topk(\${job:RAW}, up)", selecting("job" to chosen("1")).asLinked()),
            )
        }

    @Test
    fun `the query runs with an escape, with an option of the variable and with a value of the user`() =
        runTest {
            val link = selecting("job" to chosen("a\"b"))
            val plain = selecting("job" to chosen("other"))

            assertEquals("""up{job="a\"b"}""", EngineBench(this).answer(typed, "up{job=\"\$job\"}", link.asLinked()))
            assertEquals(
                "up{job=~\"other\"}",
                EngineBench(this).answer(typed, "up{job=~\"\${job:regex}\"}", plain.asLinked()),
            )
            assertEquals("x a\"b", EngineBench(this).answer(offered, "x \${job:raw}", link.asLinked()))
            assertEquals("x a\"b", EngineBench(this).answer(typed, "x \${job:raw}", link))
            assertEquals(
                "x node,a\"b",
                EngineBench(this).answer(offered, "x \${job:raw}", selecting("job" to VariableValue.All).asLinked()),
            )
        }

    @Test
    fun `an option and the text for All can have the value of another variable`() =
        runTest {
            val link = selecting("job" to chosen("x")).asLinked()
            val custom = customVariable("other", optionsOf("a\$job"), SINGLE)
            val withText = customVariable("other", optionsOf("a", "b"), MULTI_WITH_ALL.copy(allValue = "\${job:raw}"))

            assertEquals(
                StackError.LinkedValueRefused(setOf("other")),
                EngineBench(this).answer(listOf(typed, custom), "up \${other:raw}", link),
            )
            val all = selecting("other" to VariableValue.All)
            assertEquals(
                REFUSED,
                EngineBench(this)
                    .answer(listOf(typed, withText), "up \$other", link.copy(values = link.values + all.values)),
            )
        }

    @Test
    fun `the query of a variable is not sent either, and the variable names the reason`() =
        runTest {
            val host = queryVariable("host", query = "label_values(up{job=\"\${job:raw}\"}, host)")
            val bench = EngineBench(this)

            val resolved =
                bench.resolve(dashboard(variables = listOf(typed, host)), selecting("job" to chosen("x")).asLinked())

            assertEquals(VariableProblem.Failed(REFUSED), resolved.variables.last().problem)
            assertEquals(emptyList<String>(), bench.source.queries)
        }

    @Test
    fun `a value counts as one of the user after a choice in the app`() =
        runTest {
            val link = selecting("job" to chosen("x"), "other" to chosen("y")).asLinked()
            val resolved = EngineBench(this).resolve(dashboard(variables = listOf(typed)), link)

            val after = resolved.select(link, VariableKey("job"), chosen("x"))

            assertEquals(setOf(VariableKey("other")), after.linked)
            assertEquals("up x", EngineBench(this).answer(typed, "up \${job:raw}", after))
        }

    private suspend fun EngineBench.answer(
        variable: Variable,
        query: String,
        selection: VariableSelection,
    ): Any = answer(listOf(variable), query, selection)

    // The query that Prometheus gets, or the reason why it gets none.
    private suspend fun EngineBench.answer(
        variables: List<Variable>,
        query: String,
        selection: VariableSelection,
    ): Any {
        val resolved = resolve(dashboard(rowOf(panel("1", expression = query)), variables = variables), selection)
        val state =
            viewer
                .panels(viewOf(resolved, "1"))
                .last()
                .getValue(PanelKey("1"))
        val sent =
            panels.requests
                .flatMap { it.targets }
                .map { it.expression }
        return if (state is PanelState.Failed) {
            state.error.also { assertEquals(emptyList<String>(), sent) }
        } else {
            sent.single()
        }
    }
}
