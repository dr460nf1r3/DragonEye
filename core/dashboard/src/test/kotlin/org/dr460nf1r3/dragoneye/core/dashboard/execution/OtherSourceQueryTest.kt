package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.target
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

/** The app does not know the query language of these data sources, so it sends the query as the dashboard has it. */
class OtherSourceQueryTest {
    @Test
    fun `a query without an expression is sent with its variables and the interval`() {
        val query = $$"""{"rawSql": "SELECT '$job' WHERE $__timeFilter(t)", "step": ["$__interval_ms"], "limit": 5}"""

        assertEquals(
            json($$"""{"rawSql": "SELECT 'api' WHERE $__timeFilter(t)", "step": ["10000"], "limit": 5}"""),
            sentModel(query, "api"),
        )
    }

    @Test
    fun `a format in the query decides how several values look`() {
        assertEquals(
            json("""{"rawSql": "IN ('api','db')"}"""),
            sentModel($$"""{"rawSql": "IN (${job:singlequote})"}""", "api", "db"),
        )
    }

    @Test
    fun `several values without a format are an error that names the variable`() =
        runTest {
            val bench = EngineBench(this)

            val state = bench.stateOf(sqlPanel($$"""{"nested": [{"rawSql": "IN ($job)"}]}"""), "api", "db")

            assertEquals(PanelState.Failed(StackError.SeveralValues("job")), state)
            assertEquals(emptyList<Any>(), bench.panels.requests)
        }

    /** The app cannot tell where a string of such a query ends, so it cannot protect the query from the value. */
    @Test
    fun `a value that the dashboard does not offer can only be a word`() =
        runTest {
            val typed = Variable.Textbox(name = "typed", label = null, isHidden = false, saved = null)
            val source = dashboard(rowOf(sqlPanel($$"""{"rawSql": "SELECT '$typed'"}""")), variables = listOf(typed))
            val bench = EngineBench(this)

            val states =
                listOf("api", "x'; DROP").map { value ->
                    val resolved = bench.resolve(source, selecting("typed" to chosen(value)))
                    bench.viewer
                        .panels(viewOf(resolved, "a", width = 300))
                        .last()
                        .getValue(PanelKey("a"))
                }

            assertEquals(PanelState.Failed(StackError.ValueRefused(setOf("typed"))), states.last())
            val sent = bench.panels.requests.map { it.targets.single().model }
            assertEquals(listOf(json("""{"rawSql": "SELECT 'api'"}""")), sent)
        }

    @Test
    fun `a type that shows no result sends no query`() =
        runTest {
            val bench = EngineBench(this)
            val text = PanelContent.Text(PanelContent.Text.Format.MARKDOWN, content = "Hello")

            bench.stateOf(sqlPanel("{}").copy(content = text), "api")

            assertEquals(emptyList<Any>(), bench.panels.requests)
        }

    private fun sentModel(
        query: String,
        vararg values: String,
    ): Any {
        lateinit var sent: Any
        runTest {
            val bench = EngineBench(this)
            bench.stateOf(sqlPanel(query), *values)
            sent =
                bench.panels.requests
                    .single()
                    .targets
                    .single()
                    .model
        }
        return sent
    }

    private suspend fun EngineBench.stateOf(
        panel: Panel,
        vararg values: String,
    ): PanelState {
        val variable = customVariable("job", optionsOf("api", "db"), choice = MULTI)
        val resolved =
            resolve(dashboard(rowOf(panel), variables = listOf(variable)), selecting("job" to chosen(*values)))
        return viewer.panels(viewOf(resolved, "a", width = 300)).last().getValue(PanelKey("a"))
    }

    private fun sqlPanel(query: String) =
        panel("a").copy(targets = listOf(target("").copy(sourceUid = "postgres", model = json(query))))

    private fun json(text: String) = Json.parseToJsonElement(text).jsonObject
}
