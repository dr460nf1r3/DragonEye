package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.coroutines.flow.single
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackStream
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MISSING = """{job="missing"}"""

// A label can have any text, and a link can give any text to a filter.
private val ATTACKS =
    listOf(
        """x"} |= "" or {job="node""",
        """x", job="node""",
        """x\", job="node""",
        """x" or job="node""",
        "x\\",
        """x" #""",
        "x\n" + """" or job="node""",
        "x` or job=`node",
    )

/** Loki itself says if a changed query is valid, and which labels and values it has. */
class LokiVariablesStackTest {
    private val source = LokiVariables(StackHttp(StackUser.VIEWER), ParserThreads())
    private val lines = ProxyLogSource(StackHttp(StackUser.VIEWER), StackStream(), ParserThreads())
    private val range = stackPeriod()

    @Test
    fun `each form of a variable query has the options of Loki`() =
        runTest {
            val names = listOf("instance", "job", "service_name")

            assertTrue(options("label_names()").containsAll(names + "level"))
            assertEquals(listOf("missing", "node"), options("label_values(job)"))
            assertEquals(listOf("127.0.0.1:9199"), options("label_values($MISSING, instance)"))
            assertEquals(listOf("error", "info", "warn"), options(type = "1", label = "level", stream = "{}"))
            assertEquals(listOf("1", "2", "3"), options(type = "2", label = "attempt", stream = MISSING))
            assertEquals(listOf("3"), options(type = "2", label = "attempt", stream = """$MISSING |= "refused""""))
            assertEquals(emptyList<String>(), options(type = "2", label = "unknown", stream = MISSING))
        }

    @Test
    fun `gives the text of Loki for a wrong query`() =
        runTest {
            listOf("1", "2").forEach { type ->
                val outcome = source.options(TestStack.profile, queryOf(type, label = "attempt", stream = "{job="))
                val error = (outcome as Outcome.Failure).error
                assertTrue("$error", "parse error" in (error as StackError.QueryFailed).message)
            }
        }

    @Test
    fun `offers the labels and values that the other filters leave`() =
        runTest {
            val missing = listOf(LabelFilter("job", Operator.EQUAL, listOf("missing")))
            val other = listOf(LabelFilter("job", Operator.NOT_EQUAL, listOf("missing")))

            assertEquals(
                listOf("instance", "job", "service_name"),
                source.labels(TestStack.profile, scopeOf(missing)).expectSuccess(),
            )
            assertEquals(
                listOf("127.0.0.1:9199"),
                source.values(TestStack.profile, "instance", scopeOf(missing)).expectSuccess(),
            )
            assertTrue("level" in source.labels(TestStack.profile, scopeOf(other)).expectSuccess())
        }

    @Test
    fun `each operator selects its lines in the selector and behind a parser`() =
        runTest {
            val expected =
                mapOf(
                    Operator.EQUAL to 1,
                    Operator.NOT_EQUAL to 3,
                    Operator.MATCHES to 1,
                    Operator.NOT_MATCHES to 3,
                    Operator.LESS to 1,
                    Operator.LESS_OR_EQUAL to 2,
                    Operator.GREATER to 1,
                    Operator.GREATER_OR_EQUAL to 2,
                )

            assertEquals(expected.keys, source.operators.toSet())
            assertEquals(
                expected,
                source.operators.associateWith { operator ->
                    val filter = LabelFilter("attempt", operator, listOf("2"))
                    countOf("$MISSING | logfmt | __error__=\"\"", filter)
                },
            )
            assertEquals(4, countOf("""{instance=~".+"}""", LabelFilter("job", Operator.EQUAL, listOf("missing"))))
            assertEquals(5, countOf("""{instance=~".+"}""", LabelFilter("job", Operator.NONE_OF, listOf("missing"))))
        }

    @Test
    fun `no value of a filter can add something to the query`() =
        runTest {
            listOf("""{instance=~".+"}""", """{instance=~".+"} | logfmt""").forEach { query ->
                listOf(Operator.EQUAL, Operator.ONE_OF).forEach { operator ->
                    val counts = ATTACKS.associateWith { countOf(query, LabelFilter("job", operator, listOf(it))) }
                    assertEquals("$query $operator", ATTACKS.associateWith { 0 }, counts)
                }
            }
        }

    private suspend fun countOf(
        query: String,
        filter: LabelFilter,
    ): Int {
        val filtered = checkNotNull(source.filtered(query, listOf(filter))) { query }
        val asked = LogQuery(source = "loki", expression = filtered, range = range, limit = 100)
        return lines
            .lines(TestStack.profile, asked)
            .single()
            .expectSuccess()
            .lines
            .size
    }

    private suspend fun options(text: String) = optionsOf(queryOf(text = text))

    private suspend fun options(
        type: String,
        label: String,
        stream: String,
    ) = optionsOf(queryOf(type, label, stream))

    private suspend fun optionsOf(query: SourceVariables.Query): List<String> =
        source.options(TestStack.profile, query).expectSuccess().map { it.value }

    private fun queryOf(
        type: String,
        label: String,
        stream: String,
    ) = queryOf(fields = mapOf("type" to type, "label" to label, "stream" to stream))

    private fun queryOf(
        text: String = "",
        fields: Map<String, String> = emptyMap(),
    ) = SourceVariables.Query(source = "loki", text = text, fields = fields, range = range)

    private fun scopeOf(filters: List<LabelFilter>) =
        SourceVariables.Scope(source = "loki", expressions = emptyList(), filters = filters, range = range)
}
