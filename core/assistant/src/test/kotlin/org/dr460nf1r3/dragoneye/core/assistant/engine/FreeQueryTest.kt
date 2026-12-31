package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.HOUR
import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.assistant.call
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.dataOf
import org.dr460nf1r3.dragoneye.core.assistant.finished
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolResult
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FreeQueryTest {
    private val AssistantBench.step get() = turn.steps.last()
    private val AssistantBench.result: ToolResult
        get() =
            chat.messages
                .filterIsInstance<ModelMessage.Results>()
                .last()
                .results
                .single()

    @Test
    fun `lists the data sources without the ones whose query can have a web address`() =
        runTest {
            val bench = benchWith(Access.FREE_QUERIES)

            bench.use(ToolName.LIST_DATA_SOURCES, "{}")

            val text = bench.result.content
            assertTrue(text, "- uid=shop type=mysql Shop\n" in text)
            assertTrue(text, "- uid=metrics type=prometheus Metrics default" in text)
            assertFalse(text, "uid=web" in text || "uid=new" in text)
            assertTrue(text, "2 more data sources" in text)
        }

    @Test
    fun `sends the query of the model and gives the rows`() =
        runTest {
            val bench = benchWith(Access.FREE_QUERIES)
            val names =
                Field(name = "name", labels = emptyMap(), displayName = null, column = Column.Texts(listOf("a")))
            bench.freeQueries.answer =
                { Outcome.Success(dataOf(Frame(refId = "A", name = null, fields = listOf(names)))) }

            bench.use(input = """{"source": "shop", "query": $ORDERS, "from": "now-2h", "to": "now-1h"}""")

            val sent = bench.freeQueries.sent.single()
            assertEquals("shop", sent.source.uid)
            assertEquals(ORDERS, sent.model.toString())
            assertEquals(TimeRange(start = NOW - HOUR.multipliedBy(2), end = NOW - HOUR), sent.range)
            assertEquals(60_000L to 60, sent.intervalMilliseconds to sent.maxDataPoints)
            assertTrue(bench.result.content, "- name=a\n" in bench.result.content)
            assertEquals(StepState.Loaded(ResultSize(1, ResultSize.Unit.ROWS)), bench.step.state)
        }

    /** The user must see everything that a query did, and not only its harmless start. */
    @Test
    fun `the step has the whole query and the name of its data source`() =
        runTest {
            val bench = benchWith(Access.FREE_QUERIES)
            val query = """{"rawSql":"SELECT '${"x".repeat(9_000)}'\n\u202E DROP TABLE orders"}"""

            bench.use(input = """{"source": "shop", "query": $query}""")

            assertEquals("Shop", bench.step.source)
            assertEquals(query, bench.step.query)
        }

    @Test
    fun `the model cannot send the query to another data source`() =
        runTest {
            val bench = benchWith(Access.FREE_QUERIES)
            val fields =
                """"datasource": {"uid": "web"}, "Datasource": "web", "datasourceId": 7, "refId": "B", "maxDataPoints": 9"""

            bench.use(input = """{"source": "shop", "query": {"rawSql": "SELECT 1", $fields}}""")
            assertEquals(
                """{"rawSql":"SELECT 1"}""",
                bench.freeQueries.sent
                    .single()
                    .model
                    .toString(),
            )
            assertEquals("""{"rawSql":"SELECT 1"}""", bench.step.query)

            bench.freeQueries.sent.clear()
            bench.use(input = """{"source": "shop", "query": {"parts": [{"DataSource": {"uid": "web"}}]}}""")
            assertTrue(bench.result.isError && "`DataSource`" in bench.result.content)

            listOf("web", "new", "none", "-- Mixed --", "-- Dashboard --", "-- Grafana --", "grafana", "__expr__")
                .forEach { uid ->
                    bench.use(input = """{"source": "$uid", "query": {}}""")
                    assertTrue(uid, bench.result.isError && "list_data_sources" in bench.result.content)
                }
            assertEquals(emptyList<Any>(), bench.freeQueries.sent)
        }

    @Test
    fun `an old chat cannot send a query after the access became lower`() =
        runTest {
            listOf(Access.READ_ONLY, Access.SUGGEST_CHANGES).forEach { lower ->
                val bench = benchWith(Access.FREE_QUERIES)
                bench.use()
                bench.allow(lower)

                bench.use()
                assertTrue(bench.result.content, bench.result.isError && "lowered the access" in bench.result.content)
                bench.use(ToolName.LIST_DATA_SOURCES, "{}")
                assertTrue(bench.result.isError)
                assertEquals(1, bench.freeQueries.sent.size)
            }
        }

    /** The app asks for the data sources first, and the user can lower the access in this time. */
    @Test
    fun `a lower access counts until the query leaves the phone`() =
        runTest {
            val bench = benchWith(Access.FREE_QUERIES)
            bench.catalog.whileListing = { bench.allow(Access.SUGGEST_CHANGES) }

            bench.use()

            assertTrue(bench.result.isError)
            assertEquals(emptyList<Any>(), bench.freeQueries.sent)
        }

    @Test
    fun `a lost answer is not repeated, and the model knows that the query can have had an effect`() =
        runTest {
            val bench = benchWith(Access.FREE_QUERIES)
            bench.freeQueries.answer = { Outcome.Failure(StackError.AnswerLost) }

            bench.use()

            assertEquals(1, bench.freeQueries.sent.size)
            assertTrue(bench.result.content, bench.result.isError && EFFECT in bench.result.content)
        }

    @Test
    fun `a query without an answer ends after 30 seconds`() =
        runTest {
            val bench = benchWith(Access.FREE_QUERIES)
            bench.freeQueries.answer = { awaitCancellation() }

            bench.use()
            advanceTimeBy(AssistantLimits.FREE_QUERY_TIME.toMillis() - 1)
            assertEquals(StepState.Running, bench.step.state)
            advanceTimeBy(2)
            runCurrent()

            assertTrue(bench.result.content, "30 seconds" in bench.result.content && EFFECT in bench.result.content)
            assertEquals(1, bench.freeQueries.sent.size)
        }

    @Test
    fun `the model learns that a stopped query can have had an effect`() =
        runTest {
            val bench = benchWith(Access.FREE_QUERIES)
            bench.freeQueries.answer = { awaitCancellation() }

            bench.use()
            bench.run { stop() }

            assertTrue(bench.result.content, EFFECT in bench.result.content)
        }

    private fun TestScope.benchWith(access: Access): AssistantBench {
        val bench = AssistantBench(this)
        bench.allow(access)
        bench.catalog.sources +=
            listOf(
                DataSource(uid = "metrics", name = "Metrics", type = "prometheus", isDefault = true),
                DataSource(uid = "shop", name = "Shop", type = "mysql", isDefault = false),
                DataSource(uid = "web", name = "Web", type = "yesoreyeram-infinity-datasource", isDefault = false),
                DataSource(uid = "new", name = "New", type = "example-new-datasource", isDefault = false),
            )
        return bench
    }

    private fun AssistantBench.use(
        tool: ToolName = ToolName.QUERY_DATA_SOURCE,
        input: String = """{"source": "shop", "query": $ORDERS}""",
    ) {
        model.answers(finished("", call(tool, input)))
        model.answers(finished("Done."))
        ask()
    }

    private companion object {
        const val ORDERS = """{"rawSql":"SELECT name FROM orders LIMIT 9","format":"table"}"""
        const val EFFECT = "can have had an effect"
    }
}
