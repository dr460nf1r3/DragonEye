package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VariableResolutionTest {
    private val job = queryVariable("job", query = "label_values(up, job)", MULTI_WITH_ALL)
    private val instance = queryVariable("instance", query = "label_values(up{job=~\"\$job\"}, instance)")

    @Test
    fun `queries a variable after the ones that it uses, in any order of the dashboard`() =
        runTest {
            val bench = benchAnswering("label_values(up, job)" to listOf("node", "app"))

            val resolved =
                bench.resolve(dashboard(variables = listOf(instance, job)), selecting("job" to chosen("app")))

            assertEquals(
                listOf("label_values(up, job)", "label_values(up{job=~\"app\"}, instance)"),
                bench.labels.queries,
            )
            assertEquals(listOf("instance", "job"), resolved.variables.map { it.variable.name })
        }

    @Test
    fun `queries variables that do not use each other at the same time`() =
        runTest {
            val bench = EngineBench(this)
            bench.labels.answer = {
                delay(1_000)
                Outcome.Success(emptyList())
            }

            bench.resolve(dashboard(variables = listOf(job, queryVariable("zone", query = "label_values(zone)"))))

            assertEquals(1_000, currentTime)
        }

    @Test
    fun `ends when two variables use each other`() =
        runTest {
            val first = queryVariable("a", query = "label_values(up{b=\"\$b\"}, a)")
            val second = queryVariable("b", query = "label_values(up{a=\"\$a\"}, b)")
            val bench = benchAnswering("label_values(up{b=\"\$b\"}, a)" to listOf("x"))

            bench.resolve(dashboard(variables = listOf(first, second)))

            assertEquals("label_values(up{a=\"x\"}, b)", bench.labels.queries.last())
        }

    @Test
    fun `ends when two variables have the same name`() =
        runTest {
            val resolved = EngineBench(this).resolve(dashboard(variables = listOf(job, job)))

            assertEquals(listOf("job", "job"), resolved.variables.map { it.variable.name })
        }

    @Test
    fun `understands each query function`() =
        runTest {
            val expected =
                mapOf(
                    "label_names()" to "label_names()",
                    "label_names(node_load)" to """label_names({__name__=~".*node_load.*"})""",
                    "label_values(job)" to "label_values(job)",
                    """label_values(up{a="b, c"}, job)""" to """label_values(up{a="b, c"}, job)""",
                    "metrics(node_.*)" to "metrics(node_.*)",
                    "query_result(topk(3, up))" to "query_result(topk(3, up))",
                    "query_result(rate(up[\$__range]))" to "query_result(rate(up[3600s]))",
                    """up{job="node"}""" to """series(up{job="node"})""",
                )

            expected.forEach { (query, request) ->
                val bench = EngineBench(this)
                bench.resolve(dashboard(variables = listOf(queryVariable("x", query = query))))
                assertEquals(listOf(request), bench.labels.queries)
            }
        }

    @Test
    fun `the labels of the metrics that contain a text have no name of the metric`() =
        runTest {
            val labels = listOf("__name__", "instance", "job")
            val bench = benchAnswering("label_names()" to labels, METRICS_WITH_UP to labels)
            val variables = listOf("up", "").map { queryVariable("x$it", query = "label_names($it)") }

            val resolved = bench.resolve(dashboard(variables = variables))

            assertEquals(listOf("instance", "job"), resolved.optionValues("xup"))
            assertEquals(labels, resolved.optionValues("x"))
        }

    @Test
    fun `a query without a function gives the series of the time range`() =
        runTest {
            val bench = benchAnswering("series(up)" to listOf("up{job=\"my app\"}"))

            val resolved = bench.resolve(dashboard(variables = listOf(queryVariable("x", query = "up"))))

            assertEquals(chosen("up{job=\"my app\"}"), resolved.valueOf("x"))
        }

    @Test
    fun `keeps the part of the selection that is still an option`() =
        runTest {
            val dashboard = dashboard(variables = listOf(job.copy(hasTimeRefresh = true)))
            val bench = benchAnswering("label_values(up, job)" to listOf("app", "db", "node"))
            val before = TimeWindow(from = "now-1d", to = "now")
            val earlier = EarlierResolution(bench.resolve(dashboard, window = before), VariableSelection(), before)

            val some =
                bench.resolve(dashboard, selecting("job" to chosen("node", "gone", "app")), earlier = earlier)
            val none = bench.resolve(dashboard, selecting("job" to chosen("gone")), earlier = earlier)

            assertEquals(chosen("node", "app"), some.valueOf("job"))
            assertEquals(VariableValue.All, none.valueOf("job"))
        }

    @Test
    fun `uses the first option when nothing is selected and there is no All`() =
        runTest {
            val bench = benchAnswering("label_values(up{job=~\"\"}, instance)" to listOf("a:9100", "b:9100"))
            val empty = customVariable("job", options = emptyList())

            val resolved =
                bench
                    .resolve(dashboard(variables = listOf(empty, instance)), selecting("instance" to VariableValue.All))

            assertEquals(chosen("a:9100"), resolved.valueOf("instance"))
        }

    @Test
    fun `the selection of the user wins over the saved value`() =
        runTest {
            val top = customVariable("top", optionsOf("5", "10", "20"), saved = chosen("10"))
            val bench = EngineBench(this)

            assertEquals(chosen("10"), bench.resolve(dashboard(variables = listOf(top))).valueOf("top"))
            val selected = bench.resolve(dashboard(variables = listOf(top)), selecting("top" to chosen("20")))
            assertEquals(chosen("20"), selected.valueOf("top"))
        }

    @Test
    fun `gives the saved value of a constant and of a type that the app does not know`() =
        runTest {
            val constant = Variable.Constant(name = "env", label = null, isHidden = true, saved = chosen("test"))
            val note =
                Variable
                    .Unsupported(
                        name = "note",
                        label = null,
                        isHidden = false,
                        saved = chosen("text"),
                        typeName = "textbox",
                    )
            val unknown =
                Variable.Unsupported(name = "filter", label = null, isHidden = false, saved = null, typeName = "adhoc")

            val resolved =
                EngineBench(this).resolve(
                    dashboard(variables = listOf(constant, note, unknown)),
                    selecting("env" to chosen("production")),
                )

            assertEquals(listOf(chosen("test"), chosen("text"), chosen()), resolved.variables.map { it.value })
        }

    @Test
    fun `keeps each text that the user typed`() =
        runTest {
            val note = Variable.Textbox(name = "note", label = null, isHidden = false, saved = chosen("text"))
            val bench = EngineBench(this)
            val dashboard = dashboard(variables = listOf(note))

            assertEquals(chosen("text"), bench.resolve(dashboard).valueOf("note"))
            assertEquals(
                chosen("a b"),
                bench.resolve(dashboard, selecting("note" to chosen("a b"))).valueOf("note"),
            )
            val empty = bench.resolve(dashboard(variables = listOf(note.copy(saved = null))))
            assertEquals(chosen(""), empty.valueOf("note"))
        }

    @Test
    fun `the interval in a query is the scrape interval of its data source`() =
        runTest {
            val query = "query_result(rate(up[\$__interval]) > \$__interval_ms)"
            val variables =
                listOf("prom", "other").map { queryVariable(it, query = query, source = it) }
            val bench = EngineBench(this)

            bench.resolve(dashboard(variables = variables).copy(scrapeIntervals = mapOf("prom" to "1m")))

            val expected = listOf("rate(up[1m]) > 60000", "rate(up[15s]) > 15000").map { "query_result($it)" }
            assertEquals(expected, bench.labels.queries)
        }

    @Test
    fun `keeps the automatic interval that is not in the list`() =
        runTest {
            val auto = VariableValue.Chosen(listOf(VariableOption(text = "auto", value = "\$__auto")))
            val step =
                Variable
                    .Interval(
                        name = "step",
                        label = null,
                        isHidden = false,
                        saved = auto,
                        options = optionsOf("1m", "5m"),
                    )

            val resolved = EngineBench(this).resolve(dashboard(variables = listOf(step)))

            assertEquals(auto, resolved.valueOf("step"))
        }

    @Test
    fun `offers the data sources of the type and finds a saved one by its name`() =
        runTest {
            val bench = benchWithSources()

            val resolved = bench.resolve(dashboard(variables = listOf(sourceVariable(saved = chosen("Second")))))

            val second = VariableOption(text = "Second", value = "uid-2")
            assertEquals(VariableValue.Chosen(listOf(second)), resolved.valueOf("source"))
            assertEquals(listOf("uid-1", "uid-2"), resolved.optionValues("source"))
        }

    @Test
    fun `the saved data source with the name default is the default one`() =
        runTest {
            val bench = benchWithSources()
            val dependent = queryVariable("job", query = "label_values(job)", source = "\${source}")

            val resolved =
                bench.resolve(dashboard(variables = listOf(sourceVariable(saved = chosen("default")), dependent)))

            assertEquals(listOf("Second"), (resolved.valueOf("source") as VariableValue.Chosen).options.map { it.text })
        }

    @Test
    fun `filters the data sources by their name`() =
        runTest {
            val resolved =
                benchWithSources().resolve(dashboard(variables = listOf(sourceVariable(null, regex = "/^Fir/"))))

            assertEquals(listOf("uid-1"), resolved.optionValues("source"))
        }

    @Test
    fun `a failed query keeps the value and does not stop the other variables`() =
        runTest {
            val bench = EngineBench(this)
            bench.labels.answer = { query ->
                if ("instance" in query) Outcome.Success(listOf("a:9100")) else Outcome.Failure(BAD_QUERY)
            }

            val resolved =
                bench.resolve(dashboard(variables = listOf(job, instance)), selecting("job" to chosen("node")))

            assertEquals(chosen("node"), resolved.valueOf("job"))
            assertEquals(chosen("a:9100"), resolved.valueOf("instance"))
            assertTrue("The log has no line about job", bench.logger.lines.any { "job" in it })
        }

    @Test(timeout = 10_000)
    fun `a regular expression that cannot be used is the problem of its variable`() =
        runTest {
            val bench = EngineBench(this)
            bench.labels.answer = { Outcome.Success(listOf("x".repeat(100))) }
            val variables =
                mapOf("/(/" to false, "/(x+x+)+y/" to true).map { (regex, isSlow) ->
                    queryVariable("slow $isSlow", query = "label_values(up, job)", regex = regex)
                }

            val resolved = bench.resolve(dashboard(variables = variables)).variables

            val problems = listOf(StackError.RegexRefused("/(/", false), StackError.RegexRefused("/(x+x+)+y/", true))
            assertEquals(problems.map { VariableProblem.Failed(it) }, resolved.map { it.problem })
        }

    @Test
    fun `fails when the stack does not accept any query`() =
        runTest {
            listOf(StackError.Unreachable, StackError.SignedOut).forEach { error ->
                val bench = EngineBench(this)
                bench.labels.answer = { Outcome.Failure(error) }

                val resolved =
                    bench.resolution(dashboard(variables = listOf(job)))

                assertEquals(Outcome.Failure(error), resolved)
            }
        }

    @Test
    fun `fails when the time window is not a period`() =
        runTest {
            listOf(TimeWindow(from = "now", to = "now-1h"), TimeWindow(from = "now-1x", to = "now")).forEach { window ->
                val resolved = EngineBench(this).resolution(dashboard(), window = window)

                assertTrue("$window gives $resolved", (resolved as? Outcome.Failure)?.error is StackError.Malformed)
            }
        }

    private fun ResolvedDashboard.valueOf(name: String) = variables.single { it.variable.name == name }.value

    private fun ResolvedDashboard.optionValues(name: String) =
        variables.single { it.variable.name == name }.options.map { it.value }

    private fun TestScope.benchAnswering(vararg answers: Pair<String, List<String>>) =
        EngineBench(this).apply { labels.answer = { Outcome.Success(answers.toMap()[it].orEmpty()) } }

    private fun TestScope.benchWithSources() =
        EngineBench(this).apply {
            catalog.sources +=
                listOf(
                    DataSource(uid = "uid-1", name = "First", type = "prometheus", isDefault = false),
                    DataSource(uid = "uid-3", name = "Logs", type = "loki", isDefault = false),
                    DataSource(uid = "uid-2", name = "Second", type = "prometheus", isDefault = true),
                )
        }

    private companion object {
        const val METRICS_WITH_UP = """label_names({__name__=~".*up.*"})"""
        val BAD_QUERY = StackError.Server(status = 400, message = "parse error")
    }
}
