package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.SERVER_EXPRESSION_SOURCE
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.target
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

private val REFUSED = StackError.ValueRefused(setOf("job"))

/** Another person can write a link, so a value that the dashboard does not offer never changes how a query is built. */
class FreeValueTest {
    private val typed = Variable.Textbox(name = "job", label = null, isHidden = false, saved = null)
    private val offered = customVariable("job", optionsOf("node", "a\"b"), MULTI_WITH_ALL)

    @Test
    fun `a value outside of a string can only be a name, a number or a duration`() =
        runTest {
            listOf(
                $$"rate($job[5m])" to "up[5m]) or vector(1) or rate(up",
                $$"topk($job, up)" to "1, up) or topk(1",
                $$"topk(${job:csv}, up)" to "1, up",
                $$"up or ${job:pipe}" to "up or up",
                $$"up[$job]" to "5m] offset 1d",
                $$"up + ${job:raw}" to "-5",
                $$"up + ${job:text}" to "a b",
            ).forEach { (query, value) ->
                assertEquals(query, REFUSED, EngineBench(this).answer(typed, query, selecting("job" to chosen(value))))
            }
            listOf("up" to "up", "5" to "5", "0.95" to "0.95", "1h30m" to "1h30m", "a:b_c" to "a:b_c", "" to "")
                .forEach { (value, text) ->
                    val link = selecting("job" to chosen(value))
                    assertEquals("up $text", EngineBench(this).answer(typed, $$"up $job", link))
                    assertEquals("up $text", EngineBench(this).answer(typed, $$"up ${job:raw}", link))
                }
        }

    @Test
    fun `a value in a string stays in it, whatever its format is`() =
        runTest {
            val link = selecting("job" to chosen("""x"} or up{job="y\"""))
            val escaped = """x\"} or up{job=\"y\\"""

            listOf($$"$job", $$"${job:raw}", $$"[[job:csv]]", $$"${job:text}", $$"${job:pipe}").forEach { reference ->
                assertEquals(
                    """up{job="$escaped"}""",
                    EngineBench(this).answer(typed, """up{job="$reference"}""", link),
                )
            }
            assertEquals(
                """up{job=~"a\\.b"}""",
                EngineBench(this).answer(typed, $$"""up{job=~"${job:regex}"}""", selecting("job" to chosen("a.b"))),
            )
        }

    @Test
    fun `an option of the variable is a part of the query as in Grafana`() =
        runTest {
            val option = selecting("job" to chosen("a\"b"))
            val all = selecting("job" to VariableValue.All)

            assertEquals("x a\"b", EngineBench(this).answer(offered, $$"x ${job:raw}", option))
            assertEquals("x node,a\"b", EngineBench(this).answer(offered, $$"x ${job:raw}", all))
            assertEquals(
                REFUSED,
                EngineBench(this).answer(offered, $$"x ${job:raw}", selecting("job" to chosen("a b"))),
            )
        }

    @Test
    fun `the empty value and the saved one belong to the dashboard`() =
        runTest {
            val saved = typed.copy(saved = chosen("up or down"))
            val query = $$"x ${job:raw}"

            assertEquals("x up or down", EngineBench(this).answer(saved, query, VariableSelection()))
            assertEquals(
                "x up or down",
                EngineBench(this).answer(saved, query, selecting("job" to chosen("up or down"))),
            )
            assertEquals("x ", EngineBench(this).answer(saved, query, selecting("job" to chosen(""))))
            assertEquals("x ", EngineBench(this).answer(typed, query, VariableSelection()))
        }

    @Test
    fun `an option and the text for All can have the value of another variable`() =
        runTest {
            val link = selecting("job" to chosen("x) or (y"))
            val custom = customVariable("other", optionsOf($$"a$job"), SINGLE)
            val withText = customVariable("other", optionsOf("a", "b"), MULTI_WITH_ALL.copy(allValue = $$"${job:raw}"))

            assertEquals(
                StackError.ValueRefused(setOf("other")),
                EngineBench(this).answer(listOf(typed, custom), $$"up ${other:raw}", link),
            )
            val all = link.copy(values = link.values + ("other" to VariableValue.All))
            assertEquals(REFUSED, EngineBench(this).answer(listOf(typed, withText), $$"up $other", all))
            assertEquals(
                """up{a="x) or (y"}""",
                EngineBench(this).answer(listOf(typed, withText), $$"""up{a="$other"}""", all),
            )
        }

    @Test
    fun `the query of a variable is not sent either, and the variable names the reason`() =
        runTest {
            val host = queryVariable("host", query = $$"label_values($job, host)")
            val bench = EngineBench(this)

            val resolved =
                bench.resolve(dashboard(variables = listOf(typed, host)), selecting("job" to chosen("up, x) (")))

            assertEquals(VariableProblem.Failed(REFUSED), resolved.variables.last().problem)
            assertEquals(emptyList<String>(), bench.source.queries)
        }

    @Test
    fun `an expression of the server gets no other value either`() =
        runTest {
            val panel =
                panel("1").copy(
                    targets =
                        listOf(
                            target("up"),
                            target($$"$A * $job").copy(refId = "B", sourceUid = SERVER_EXPRESSION_SOURCE),
                        ),
                )
            val hostile = selecting("job" to chosen($$"2 + $B"))

            assertEquals(REFUSED, EngineBench(this).answer(listOf(typed), panel, hostile))
            assertEquals(
                listOf("up", $$"$A * 2"),
                EngineBench(this).answer(listOf(typed), panel, selecting("job" to chosen("2"))),
            )
        }

    private suspend fun EngineBench.answer(
        variable: Variable,
        query: String,
        selection: VariableSelection,
    ): Any = answer(listOf(variable), query, selection)

    private suspend fun EngineBench.answer(
        variables: List<Variable>,
        query: String,
        selection: VariableSelection,
    ): Any {
        val sent = answer(variables, panel("1", expression = query), selection)
        return if (sent is List<*>) checkNotNull(sent.single()) else sent
    }

    // The queries that Grafana gets, or the reason why it gets none.
    private suspend fun EngineBench.answer(
        variables: List<Variable>,
        panel: Panel,
        selection: VariableSelection,
    ): Any {
        val resolved = resolve(dashboard(rowOf(panel), variables = variables), selection)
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
            sent
        }
    }
}
