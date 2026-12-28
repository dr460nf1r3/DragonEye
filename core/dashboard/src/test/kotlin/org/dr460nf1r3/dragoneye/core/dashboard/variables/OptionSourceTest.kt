package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable.FixedOptions.Place
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

private val BAD_QUERY = StackError.Server(status = 400, message = "parse error")

/**
 * The cases about several data sources and about fixed options follow
 * `packages/scenes/src/variables/variants/query/QueryVariable.test.tsx` of Grafana Scenes 9.3.0 (Apache-2.0).
 */
class OptionSourceTest {
    private val sources =
        sourceVariable(saved = null).copy(choice = MULTI_WITH_ALL, saved = VariableValue.All)
    private val job = queryVariable("job", query = "jobs", source = "\${source}")

    @Test
    fun `asks each selected data source and joins the options`() =
        runTest {
            val bench = benchWithSources()
            bench.source.answer = { Outcome.Success(listOf("app", "db-${bench.source.requests.last().source}")) }

            val found = bench.resolve(dashboard(variables = listOf(sources, job))).variable("job")

            assertEquals(listOf("uid-1", "uid-2"), bench.source.requests.map { it.source })
            assertEquals(listOf("app", "db-uid-1", "db-uid-2"), found.options.map { it.value })
        }

    @Test
    fun `one data source that fails does not hide the options of the other one`() =
        runTest {
            val bench = benchWithSources()
            bench.source.answer = {
                val isFirst =
                    bench.source.requests
                        .last()
                        .source == "uid-1"
                if (isFirst) Outcome.Failure(BAD_QUERY) else Outcome.Success(listOf("app"))
            }

            val found = bench.resolve(dashboard(variables = listOf(sources, job))).variable("job")

            assertEquals(listOf("app") to null, found.options.map { it.value } to found.problem)
        }

    /** Prometheus and Loki do not know the names that start with two underscores. */
    @Test
    fun `the query has the period of the dashboard`() =
        runTest {
            val bench = EngineBench(this)
            val query = $$"query_result(rate(up[$__range])) $__from"

            bench.resolve(dashboard(variables = listOf(job.copy(sourceUid = "prom", query = query))))

            assertEquals(listOf("query_result(rate(up[3600s])) 1798282800000"), bench.source.queries)
        }

    @Test
    fun `a failed query and a data source of another type tell why there are no options`() =
        runTest {
            val bench = EngineBench(this).apply { source.answer = { Outcome.Failure(BAD_QUERY) } }
            val rows = queryVariable("rows", query = "x", source = "sql")
            val dashboard = dashboard(variables = listOf(job.copy(sourceUid = "prom"), rows))
            val typed = dashboard.copy(sourceTypes = dashboard.sourceTypes + ("sql" to "mysql"))

            val found = bench.resolve(typed, selecting("job" to chosen("a"), "rows" to chosen("b"))).variables

            assertEquals(
                listOf(VariableProblem.Failed(BAD_QUERY), VariableProblem.OtherSource("mysql")),
                found.map { it.problem },
            )
            assertEquals(listOf(chosen("a"), chosen("b")), found.map { it.value })
        }

    @Test
    fun `puts fixed options before, behind or between the ones of the query`() =
        runTest {
            val fixed =
                listOf(VariableOption(text = "My db", value = "db"), VariableOption(text = "my zone", value = "zone"))
            val expected =
                mapOf(
                    Place.BEFORE to listOf("db", "zone", "app", "node"),
                    Place.AFTER to listOf("app", "node", "db", "zone"),
                    Place.SORTED to listOf("app", "db", "zone", "node"),
                )

            val found =
                expected.mapValues { (place, _) ->
                    val variable =
                        job.copy(
                            sourceUid = "prom",
                            fixed = Variable.FixedOptions(fixed, place),
                            sort = Variable.Sort(Variable.Sort.Order.ALPHABETICAL_IGNORE_CASE, isDescending = false),
                        )
                    val bench = benchAnswering("node", "db", "app")
                    bench.resolve(dashboard(variables = listOf(variable))).variable("job").options
                }

            assertEquals(expected, found.mapValues { (_, options) -> options.map { it.value } })
            assertEquals("My db", found.getValue(Place.BEFORE).first().text)
        }

    @Test
    fun `an empty query has no options and asks nothing`() =
        runTest {
            val bench = benchAnswering("app")
            val fixed = Variable.FixedOptions(optionsOf("own"), Place.BEFORE)

            val found = bench.resolve(dashboard(variables = listOf(job.copy(query = "", fixed = fixed))))

            assertEquals(listOf("own"), found.variable("job").options.map { it.value })
            assertEquals(emptyList<String>(), bench.source.queries)
        }

    @Test
    fun `the regular expression can use a variable, whose value is no expression`() =
        runTest {
            val name = Variable.Textbox(name = "name", label = null, isHidden = false, saved = chosen("a.b"))
            val filtered = job.copy(sourceUid = "prom", regex = "/^\$name/")

            val found = benchAnswering("a.b1", "axb2").resolve(dashboard(variables = listOf(filtered, name)))

            assertEquals(listOf("a.b1"), found.variable("job").options.map { it.value })
        }

    @Test
    fun `the parts of a query and the options keep their names and their fields`() =
        runTest {
            val bench = benchAnswering("app")
            bench.source.fields = mapOf("app" to mapOf("team" to "red"))
            val note = Variable.Textbox(name = "note", label = null, isHidden = false, saved = chosen("up"))
            val variable = job.copy(sourceUid = "prom", query = "", queryFields = mapOf("metric" to "\$note"))
            val user = queryVariable("user", query = "of \${job.team}")

            bench.resolve(dashboard(variables = listOf(user, variable, note)))

            assertEquals(
                mapOf("metric" to "up"),
                bench.source.requests
                    .first()
                    .fields,
            )
            assertEquals("of red", bench.source.queries.last())
        }

    @Test
    fun `the query of a Loki has the escape rules of LogQL`() =
        runTest {
            val bench = benchAnswering("app")
            val hosts =
                customVariable(
                    name = "hosts",
                    options = optionsOf("a.b", "c"),
                    choice = MULTI,
                    saved = chosen("a.b", "c"),
                )
            val stream = $$"""{host=~"$hosts"}"""
            val query = job.copy(sourceUid = "logs", query = stream, queryFields = mapOf("stream" to stream))

            bench.resolve(dashboard(variables = listOf(query, hosts)).copy(sourceTypes = mapOf("logs" to "loki")))

            val request = bench.source.requests.single()
            assertEquals(List(2) { """{host=~"a\\.b|c"}""" }, request.fields.values + request.text)
        }

    @Test
    fun `the search filter is empty until the user searches`() =
        runTest {
            val bench = benchAnswering("app")

            bench.resolve(dashboard(variables = listOf(job.copy(sourceUid = "prom", query = "a/\$__searchFilter*"))))

            assertEquals(listOf("a/*"), bench.source.queries)
        }

    @Test
    fun `an option of a custom variable and a constant can have the values of other variables`() =
        runTest {
            val hosts =
                customVariable(
                    name = "hosts",
                    options = optionsOf("a", "b"),
                    choice = MULTI,
                    saved = chosen("a", "b"),
                )
            val all = customVariable("all", optionsOf("\$hosts", "c"))
            val path =
                Variable.Constant(
                    name = "path",
                    label = null,
                    isHidden = true,
                    saved = chosen("/\$all"),
                )

            val found = EngineBench(this).resolve(dashboard(variables = listOf(path, all, hosts)))

            assertEquals(listOf("a", "b", "c"), found.variable("all").options.map { it.value })
            assertEquals(chosen("/a"), found.variable("path").value)
        }

    @Test
    fun `a switch has two values and an interval keeps the one that the user entered`() =
        runTest {
            val debug =
                Variable.Switch(
                    name = "debug",
                    label = null,
                    isHidden = false,
                    saved = chosen("no"),
                    onValue = "yes",
                    offValue = "no",
                )
            val step =
                Variable.Interval(
                    name = "step",
                    label = null,
                    isHidden = false,
                    saved = null,
                    options = optionsOf("1m", "5m"),
                )
            val dashboard = dashboard(variables = listOf(debug, step))

            val first = EngineBench(this).resolve(dashboard)
            val unset = EngineBench(this).resolve(dashboard(variables = listOf(debug.copy(saved = null))))
            val second =
                EngineBench(this).resolve(dashboard, selecting("debug" to chosen("maybe"), "step" to chosen("7m")))

            assertEquals(chosen("no"), unset.variables.single().value)
            assertEquals(listOf(chosen("no"), chosen("1m")), first.variables.map { it.value })
            assertEquals(listOf(chosen("no"), chosen("7m")), second.variables.map { it.value })
        }

    /** A dashboard is input from the server. A browser needs years for this expression. */
    @Test
    fun `an expression that needs too much time only stops its own variable`() =
        runTest {
            val slow = job.copy(sourceUid = "prom", regex = "/^(a|aa)+\\1$/")
            val fine = queryVariable("fine", query = "x", source = "prom")

            val found = benchAnswering("a".repeat(40) + "!").resolve(dashboard(variables = listOf(slow, fine)))

            val refused = StackError.RegexRefused("/^(a|aa)+\\1$/", isSlow = true)
            assertEquals(VariableProblem.Failed(refused), found.variable("job").problem)
            assertEquals(1, found.variable("fine").options.size)
        }

    /** Java refuses the first three of these expressions. */
    @Test
    fun `reads an expression as JavaScript does`() =
        runTest {
            val expected =
                mapOf(
                    """/.*{host="(.*)"}.*/""" to "web",
                    "/[^[]+/" to """up{host="web"}""",
                    """/host="(?<_h>[^"]+)/""" to "web",
                )

            val bench = benchAnswering("""up{host="web"}""")
            val inProm = job.copy(sourceUid = "prom")
            val variables = expected.keys.mapIndexed { index, regex -> inProm.copy(name = "v$index", regex = regex) }
            val found = bench.resolve(dashboard(variables = variables)).variables

            assertEquals(expected.values.toList(), found.map { it.options.single().value })
            val broken = bench.resolve(dashboard(variables = listOf(inProm.copy(regex = "/(/"))))
            val refused = StackError.RegexRefused("/(/", isSlow = false)
            assertEquals(VariableProblem.Failed(refused), broken.variable("job").problem)
        }

    private fun ResolvedDashboard.variable(name: String): ResolvedVariable =
        variables.single { it.variable.name == name }

    private fun TestScope.benchAnswering(vararg values: String) =
        EngineBench(this).apply { source.answer = { Outcome.Success(values.toList()) } }

    private fun TestScope.benchWithSources() =
        EngineBench(this).apply {
            catalog.sources +=
                listOf("uid-1", "uid-2").map { DataSource(uid = it, name = it, type = "prometheus", isDefault = false) }
        }
}
