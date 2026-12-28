package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

/** The cluster has the hosts, and only the pod loads again with the time. */
class EarlierResolutionTest {
    private val cluster = queryVariable("cluster", query = "label_values(cluster)")
    private val host = queryVariable("host", query = "label_values(up{cluster=\"\$cluster\"}, host)")
    private val pod = queryVariable("pod", query = "label_values(pod)").copy(hasTimeRefresh = true)
    private val user = queryVariable("user", query = "label_values(up{pod=\"\$pod\"}, user)")
    private val dashboard = dashboard(variables = listOf(cluster, host, pod, user))
    private val answers =
        mutableMapOf(
            "label_values(cluster)" to listOf("east", "west"),
            "label_values(up{cluster=\"east\"}, host)" to listOf("a", "b"),
            "label_values(up{cluster=\"west\"}, host)" to listOf("b", "c"),
            "label_values(pod)" to listOf("p1", "p2"),
            "label_values(up{pod=\"p1\"}, user)" to listOf("u1"),
            "label_values(up{pod=\"p2\"}, user)" to listOf("u2"),
        )

    @Test
    fun `another time loads only the variables that Grafana loads with the time`() =
        resolveAgain(window = LAST_DAY) { queries, resolved ->
            assertEquals(listOf("label_values(pod)"), queries)
            assertEquals(listOf("east", "a", "p1", "u1"), resolved.values())
        }

    /** A time such as `now-1h` has another meaning at each refresh, although its text is the same. */
    @Test
    fun `a refresh of the dashboard loads the same variables as another time`() =
        resolveAgain(isRefresh = true, prepare = { answers["label_values(pod)"] = listOf("p2") }) { queries, resolved ->
            assertEquals(listOf("label_values(pod)", "label_values(up{pod=\"p2\"}, user)"), queries)
            assertEquals(listOf("east", "a", "p2", "u2"), resolved.values())
        }

    @Test
    fun `a new first option does not replace the value on the screen`() =
        resolveAgain(isRefresh = true, prepare = { answers["label_values(pod)"] = listOf("p0", "p1") }) {
            queries,
            resolved,
            ->
            assertEquals(listOf("label_values(pod)"), queries)
            assertEquals(listOf("east", "a", "p1", "u1"), resolved.values())
        }

    @Test
    fun `a variable that fails at a refresh keeps the value on the screen`() =
        runTest {
            var isDown = false
            val refused = Outcome.Failure(StackError.QueryFailed("limit"))
            val bench = EngineBench(this)
            bench.source.answer = { if (isDown) refused else Outcome.Success(answers[it].orEmpty()) }
            val before = bench.resolve(dashboard)
            isDown = true

            val after = bench.resolve(dashboard, earlier = before.asEarlier().copy(isRefresh = true))

            assertEquals(listOf("east", "a", "p1", "u1"), after.values())
        }

    @Test
    fun `another time also loads the variables that use a value that changed with it`() =
        resolveAgain(window = LAST_DAY, prepare = { answers["label_values(pod)"] = listOf("p2") }) {
            queries,
            resolved,
            ->
            assertEquals(listOf("label_values(pod)", "label_values(up{pod=\"p2\"}, user)"), queries)
            assertEquals(listOf("east", "a", "p2", "u2"), resolved.values())
        }

    @Test
    fun `another value loads only the variables that use it`() =
        resolveAgain(selection = selecting("cluster" to chosen("west"))) { queries, resolved ->
            assertEquals(listOf("label_values(up{cluster=\"west\"}, host)"), queries)
            assertEquals(listOf("west", "b", "p1", "u1"), resolved.values())
        }

    /** The options of a variable are a part of its value while "All" is selected. */
    @Test
    fun `more options behind All load the variables that use it`() =
        runTest {
            val all = pod.copy(saved = VariableValue.All, choice = MULTI_WITH_ALL)
            val dashboard = dashboard(variables = listOf(all, user))
            val bench = EngineBench(this).apply { source.answer = { Outcome.Success(answers[it].orEmpty()) } }
            val before = bench.resolve(dashboard)
            answers["label_values(pod)"] = listOf("p1", "p2", "p3")

            bench.resolve(dashboard, window = LAST_DAY, earlier = before.asEarlier())

            assertEquals("label_values(up{pod=\"(p1|p2|p3)\"}, user)", bench.source.queries.last())
        }

    @Test
    fun `a variable that changed in the dashboard loads again`() =
        runTest {
            val bench = EngineBench(this).apply { source.answer = { Outcome.Success(answers[it].orEmpty()) } }
            val before = bench.resolve(dashboard(variables = listOf(cluster)))
            val edited = cluster.copy(query = "label_values(pod)")

            val after = bench.resolve(dashboard(variables = listOf(edited)), earlier = before.asEarlier())

            assertEquals(listOf("p1"), after.values())
        }

    @Test
    fun `a text that the user typed counts after the first load too`() =
        runTest {
            val note = Variable.Textbox(name = "note", label = null, isHidden = false, saved = chosen("text"))
            val dashboard = dashboard(variables = listOf(note))
            val bench = EngineBench(this)
            val before = bench.resolve(dashboard)

            val after = bench.resolve(dashboard, selecting("note" to chosen("typed")), earlier = before.asEarlier())

            assertEquals(listOf("typed"), after.values())
        }

    private fun resolveAgain(
        selection: VariableSelection = VariableSelection(),
        window: TimeWindow = LAST_HOUR,
        isRefresh: Boolean = false,
        prepare: () -> Unit = {},
        check: (queries: List<String>, resolved: ResolvedDashboard) -> Unit,
    ) = runTest {
        val bench = EngineBench(this).apply { source.answer = { Outcome.Success(answers[it].orEmpty()) } }
        val before = bench.resolve(dashboard)
        bench.source.requests.clear()
        prepare()

        val after =
            bench.resolve(
                dashboard = dashboard,
                selection = selection,
                window = window,
                earlier = before.asEarlier().copy(isRefresh = isRefresh),
            )

        check(bench.source.queries, after)
    }

    private fun ResolvedDashboard.asEarlier() =
        EarlierResolution(resolved = this, selection = VariableSelection(), window = LAST_HOUR)

    private fun ResolvedDashboard.values() =
        variables.map { variable -> (variable.value as VariableValue.Chosen).options.joinToString { it.value } }

    private companion object {
        val LAST_DAY = TimeWindow(from = "now-1d", to = "now")
    }
}
