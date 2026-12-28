package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.MOST_SIGNS
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Suggestions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.isSearchedByServer
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.jobVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.queryVariable
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VariableEditorTest {
    private val job = jobVariable()
    private val host = queryVariable("host", query = "\$job/\$__searchFilter")
    private val env = LabelFilter("env", Operator.EQUAL, listOf("test"))
    private val inZone = LabelFilter("zone", Operator.EQUAL, listOf("a"))
    private val filters =
        Variable.Filters(
            name = "filters",
            label = null,
            isHidden = false,
            saved = VariableValue.Filtered(listOf(inZone)),
            sourceUid = "prom",
            base = listOf(env),
        )

    @Test
    fun `a search asks with the text of the user and with the value of its own row`() =
        editing { view ->
            source.answer = { Outcome.Success(listOf("web-1")) }

            val found = editor.search(view, VariableKey("host", SectionKey("row/job=node")), "web")

            assertEquals("node/web", source.queries.last())
            assertEquals(Outcome.Success(optionsOf("web-1")), found)
        }

    @Test
    fun `offers the labels that no filter uses, from the queries of the data source`() =
        editing { view ->
            source.answer = { Outcome.Success(listOf("env", "job", "zone")) }

            val found = editor.labels(view, VariableKey("filters"))

            assertEquals(suggesting("job"), found)
            val scope = source.scopes.single()
            assertEquals(listOf("up{job=\"app\"}", "up{job=\"node\"}"), scope.expressions)
            assertEquals("prom" to listOf(env, inZone), scope.source to scope.filters)
        }

    /** Each copy of a panel has its own text, and the sheet has the ones of all copies in the memory. */
    @Test
    fun `the queries of all panels together have a limit, and the answer says that some are missing`() =
        runTest {
            val bench = EngineBench(this)

            val found = bench.labelsFor(List(9) { $$"""up{job="$job", n="$$it"}""" }, size = MOST_SIGNS / 3)

            val expressions = bench.expressions()
            assertTrue("${expressions.size} queries", expressions.sumOf { it.length } < 2 * MOST_SIGNS)
            assertFalse(found.isComplete)
        }

    @Test
    fun `equal queries of copies count one time`() =
        runTest {
            val bench = EngineBench(this)
            val copies = List(9) { $$"""up{job="$job"}""" }

            val found = bench.labelsFor(copies + $$"""last{job="$job"}""", size = MOST_SIGNS / 3)

            assertEquals(listOf("up{", "last{"), bench.expressions().map { it.substringBefore("job") })
            assertTrue(found.isComplete)
        }

    /** Only the complete text tells that two queries are equal, and that costs time for each one. */
    @Test
    fun `the work for equal queries has a limit too`() =
        runTest {
            val bench = EngineBench(this)
            val copies = List(50) { $$"""up{job="$job"}""" }

            val found = bench.labelsFor(copies + "last", size = MOST_SIGNS / 2)

            assertEquals(1, bench.expressions().size)
            assertFalse(found.isComplete)
        }

    @Test
    fun `the other filters limit the values of a label`() =
        editing { view ->
            source.answer = { Outcome.Success(listOf("a", "b")) }

            assertEquals(suggesting("a", "b"), editor.values(view, VariableKey("filters"), "zone"))
            assertEquals(listOf(env), source.scopes.single().filters)
        }

    @Test
    fun `a filter that limits nothing does not limit the values of another label`() {
        val all = LabelFilter("team", Operator.ONE_OF, listOf("\$__all"))

        editing(filters.copy(saved = VariableValue.Filtered(listOf(inZone, all)))) { view ->
            source.answer = { Outcome.Success(emptyList()) }

            editor.values(view, VariableKey("filters"), "zone")

            assertEquals(listOf(env), source.scopes.single().filters)
        }
    }

    @Test
    fun `a dashboard can name the labels itself`() =
        editing(filters.copy(labels = listOf("team", "zone"))) { view ->
            assertEquals(suggesting("team"), editor.labels(view, VariableKey("filters")))
            assertEquals(0, source.scopes.size)
        }

    @Test
    fun `offers what the data source can do with a filter`() =
        editing { view ->
            assertEquals(Outcome.Success(source.operators), editor.operators(view, VariableKey("filters")))
        }

    @Test
    fun `a data source that cannot group offers no groups`() =
        editing(filters.copy(hasGroups = true)) {
            assertTrue((resolvedFilters() as Variable.Filters).hasGroups)

            source.hasGroups = false

            assertFalse((resolvedFilters() as Variable.Filters).hasGroups)
        }

    @Test
    fun `knows the query that searches for the text of the user`() {
        assertTrue(host.isSearchedByServer)
        assertTrue(host.copy(query = "", queryFields = mapOf("stream" to "\$__searchFilter")).isSearchedByServer)
        assertFalse(host.copy(query = "label_values(job)").isSearchedByServer)
        assertFalse(job.isSearchedByServer)
    }

    @Test
    fun `a variable that does not exist and one without filters are not found`() =
        editing { view ->
            val missing = Outcome.Failure(StackError.NotFound)

            assertEquals(missing, editor.search(view, VariableKey("gone"), ""))
            assertEquals(missing, editor.labels(view, VariableKey("job")))
            assertEquals(missing, editor.operators(view, VariableKey("job")))
        }

    private fun suggesting(vararg texts: String) = Outcome.Success(Suggestions(texts.toList()))

    // The value of the variable has the size.
    private suspend fun EngineBench.labelsFor(
        queries: List<String>,
        size: Int,
    ): Suggestions {
        val long = "x".repeat(size)
        val panels = queries.mapIndexed { index, query -> panel("$index", expression = query) }.toTypedArray()
        val job = customVariable("job", optionsOf(long)).copy(saved = chosen(long))
        val view = viewOf(resolve(dashboard(rowOf(*panels), variables = listOf(job, filters))))
        source.answer = { Outcome.Success(listOf("env")) }
        return (editor.labels(view, VariableKey("filters")) as Outcome.Success).value
    }

    private fun EngineBench.expressions() = source.scopes.last().expressions

    private suspend fun EngineBench.resolvedFilters() =
        resolve(dashboard(variables = listOf(filters.copy(hasGroups = true)))).variables.single().variable

    private fun editing(
        filters: Variable.Filters = this.filters,
        check: suspend EngineBench.(DashboardView) -> Unit,
    ): TestResult =
        runTest {
            val row =
                rowOf(
                    panel("1", expression = "up{job=\"\$job\"}"),
                    panel("2").copy(targets = listOf(target("logs").copy(sourceUid = "other"))),
                    repeat = "job",
                ).copy(key = SectionKey("row"), variables = listOf(host))
            val bench = EngineBench(this)
            val view = viewOf(bench.resolve(dashboard(row, variables = listOf(job, filters))))
            bench.source.scopes.clear()
            bench.check(view)
        }
}
