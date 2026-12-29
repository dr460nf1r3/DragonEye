package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.assertParsedApart
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

private const val SELECTOR = """{job="node"}"""
private const val API = "/api/datasources/proxy/uid/loki%2F1/loki/api/v1/"
private val NODE = LabelFilter("job", operator = Operator.EQUAL, values = listOf("node"))

class LokiVariablesTest {
    private val http = FakeAuthenticatedHttp { answer(recorded("label-names.json")) }
    private val variables = LokiVariables(http, ParserThreads())
    private val range = TimeRange(start = Instant.EPOCH, end = Instant.ofEpochSecond(60))

    @Test
    fun `offers the labels and the values of a label`() =
        runTest {
            val names = listOf("instance", "job", "level", "service_name")

            assertEquals(names, options("label_names()"))
            assertEquals(names, options("label_values($SELECTOR, a_b)"))
            assertEquals(names, options(fields = mapOf("type" to "1", "label" to "a/b", "stream" to SELECTOR)))

            assertEquals(
                listOf("labels" to null, "label/a_b/values" to SELECTOR, "label/a%2Fb/values" to SELECTOR),
                requests(),
            )
        }

    @Test
    fun `offers the values of a field in the lines`() =
        runTest {
            http.answer = { answer("""{"values":["b","a"],"limit":1000}""") }
            val query = """$SELECTOR | json"""

            assertEquals(listOf("a", "b"), options(fields = mapOf("type" to "2", "label" to "a/b", "stream" to query)))

            assertEquals(listOf("detected_field/a%2Fb/values" to query), requests())
            val limit =
                http.requests
                    .single()
                    .query
                    .toMap()["limit"]
            assertEquals("1000", limit)
        }

    @Test
    fun `a field without values has no options`() =
        runTest {
            http.answer = { answer("""{"limit":1000}""") }

            assertEquals(
                emptyList<String>(),
                options(fields = mapOf("type" to "2", "label" to "x", "stream" to SELECTOR)),
            )
        }

    @Test
    fun `an unknown query has no options and asks nothing`() =
        runTest {
            assertEquals(emptyList<String>(), options("query_result(up)"))
            assertEquals(emptyList<Any>(), http.requests)
        }

    @Test
    fun `gives the error of each query`() =
        runTest {
            http.answer = { Outcome.Failure(StackError.Unreachable) }

            listOf("0", "1", "2").forEach { type ->
                val fields = mapOf("type" to type, "label" to "x", "stream" to SELECTOR)
                val outcome = variables.options(SAMPLE_PROFILE, queryOf(fields = fields))
                assertEquals(Outcome.Failure(StackError.Unreachable), outcome)
            }
        }

    @Test
    fun `offers the labels and values that the other filters leave`() =
        runTest {
            val pattern = LabelFilter("host", operator = Operator.NONE_OF, values = listOf("a.b", "c"))
            val size = LabelFilter("size", operator = Operator.GREATER, values = listOf("5"))

            variables.labels(SAMPLE_PROFILE, scopeOf(NODE, pattern, size))
            variables.values(SAMPLE_PROFILE, "level", scopeOf(NODE))

            val both = """{job="node", host!~"a\\.b|c"}"""
            assertEquals(listOf("labels" to both, "label/level/values" to SELECTOR), requests())
        }

    @Test
    fun `a label that is not a name is in no request`() =
        runTest {
            val broken = NODE.copy(label = """a="b", x""")

            assertNull(variables.filtered("""{job="j"}""", listOf(broken)))
            variables.labels(SAMPLE_PROFILE, scopeOf(NODE, broken))

            assertEquals(listOf("labels" to SELECTOR), requests())
        }

    /** Loki refuses such a selector, and the user would see no labels at all. */
    @Test
    fun `offers all labels when no filter needs a value`() =
        runTest {
            variables.labels(SAMPLE_PROFILE, scopeOf())
            variables.labels(SAMPLE_PROFILE, scopeOf(NODE.copy(operator = Operator.NOT_EQUAL)))
            variables.values(SAMPLE_PROFILE, "x", scopeOf(NODE.copy(operator = Operator.MATCHES, values = listOf("("))))

            assertEquals(listOf("labels" to null, "labels" to null, "label/x/values" to null), requests())
        }

    @Test
    fun `each operator has its form in LogQL`() {
        val expected =
            mapOf(
                Operator.EQUAL to """size="5.0"""",
                Operator.NOT_EQUAL to """size!="5.0"""",
                Operator.MATCHES to """size=~"5.0"""",
                Operator.NOT_MATCHES to """size!~"5.0"""",
                Operator.LESS to "size<5.0",
                Operator.LESS_OR_EQUAL to "size<=5.0",
                Operator.GREATER to "size>5.0",
                Operator.GREATER_OR_EQUAL to "size>=5.0",
                Operator.ONE_OF to """size=~"5\\.0|a"""",
                Operator.NONE_OF to """size!~"5\\.0|a"""",
            )

        val filters = Operator.entries.associateWith { LabelFilter("size", it, listOf("5.0", "a")) }
        assertEquals(expected, filters.mapValues { (_, filter) -> variables.textOf(listOf(filter)) })
        assertEquals(
            expected.mapValues { (_, text) -> "$SELECTOR | json | $text" },
            filters.mapValues { (_, filter) -> variables.filtered("$SELECTOR | json", listOf(filter)) },
        )
        assertEquals(
            """job="node",size<5""",
            variables.textOf(listOf(NODE, LabelFilter("size", Operator.LESS, listOf("5")))),
        )
        assertNull(variables.filtered("{job=", listOf(NODE)))
    }

    @Test
    fun `a query cannot have a label or an amount that would end it`() {
        val amount = LabelFilter("size", Operator.GREATER, listOf("5"))

        assertEquals(listOf(NODE, amount).map { true }, listOf(NODE, amount).map(variables::canHave))
        assertFalse(variables.canHave(amount.copy(values = listOf("""1 or level="x""""))))
        assertFalse(variables.canHave(NODE.copy(label = """a="b", x""")))
    }

    @Test
    fun `offers what Grafana offers for Loki`() {
        assertEquals("=, !=, =~, !~, <, <=, >, >=", variables.operators.joinToString { it.sign })
        assertFalse(variables.hasGroups)
    }

    @Test
    fun `no answer blocks the thread of the caller`() {
        assertParsedApart { http, threads ->
            val fields = mapOf("type" to "2", "label" to "x", "stream" to SELECTOR)
            LokiVariables(http, threads).options(SAMPLE_PROFILE, queryOf(fields = fields))
        }
    }

    private suspend fun options(
        text: String = "",
        fields: Map<String, String> = emptyMap(),
    ): List<String> {
        val options = variables.options(SAMPLE_PROFILE, queryOf(text, fields)).expectSuccess()
        assertEquals(options.map { it.value }, options.map { it.text })
        return options.map { it.value }
    }

    private fun queryOf(
        text: String = "",
        fields: Map<String, String>,
    ) = SourceVariables.Query(source = "loki/1", text = text, fields = fields, range = range)

    private fun scopeOf(vararg filters: LabelFilter) =
        SourceVariables.Scope(
            source = "loki/1",
            expressions = listOf("""{job="other"}"""),
            filters = filters.toList(),
            range = range,
        )

    private fun requests(): List<Pair<String, String?>> =
        http.requests.map { request ->
            val query = request.query.toMap()
            assertEquals(listOf(range.start, range.end).map { "$it" }, listOf(query["start"], query["end"]))
            request.path.removePrefix(API) to query["query"]
        }

    private fun answer(body: String) = Outcome.Success(ApiResponse(status = 200, body = body))
}
