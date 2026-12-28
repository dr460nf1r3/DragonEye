package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class PrometheusVariablesTest {
    private val http =
        FakeAuthenticatedHttp { Outcome.Success(ApiResponse(200, """{"data": ["node", "instance", "job"]}""")) }
    private val variables = PrometheusVariables(http, ParserThreads())
    private val node = LabelFilter("job", LabelFilter.Operator.EQUAL, listOf("node"))

    @Test
    fun `offers the labels of the series in the queries`() =
        runTest {
            val scope = scopeOf("sum(rate(a[5m])) / b", "a", filters = listOf(node))

            assertEquals(Outcome.Success(listOf("instance", "job", "node")), variables.labels(SAMPLE_PROFILE, scope))

            assertEquals(listOf("""a{job="node"}""", """b{job="node"}"""), matches())
        }

    @Test
    fun `offers the values that a label has with the other filters`() =
        runTest {
            variables.values(SAMPLE_PROFILE, "instance", scopeOf("sum(up{", filters = listOf(node)))

            assertEquals(listOf("""{job="node"}"""), matches())
            assertEquals(
                "label/instance/values",
                http.requests
                    .single()
                    .path
                    .substringAfter("/api/v1/"),
            )
        }

    @Test
    fun `asks for all labels when no query has a selector`() =
        runTest {
            variables.labels(SAMPLE_PROFILE, scopeOf("1 + 1"))

            assertEquals(emptyList<String>(), matches())
        }

    @Test
    fun `asks in parts for the labels of many queries`() =
        runTest {
            val scope = scopeOf(*Array(45) { "metric_$it" })

            assertEquals(Outcome.Success(listOf("instance", "job", "node")), variables.labels(SAMPLE_PROFILE, scope))

            assertEquals(listOf(20, 20, 5), http.requests.map { it.query.count { (name, _) -> name == "match[]" } })
        }

    @Test
    fun `gives the error of the first part`() =
        runTest {
            http.answer = { Outcome.Failure(StackError.Unreachable) }

            val labels = variables.labels(SAMPLE_PROFILE, scopeOf(*Array(45) { "metric_$it" }))

            assertEquals(Outcome.Failure(StackError.Unreachable), labels)
            assertEquals(1, http.requests.size)
        }

    @Test
    fun `a query has a filter only with an operator of PromQL`() {
        val expected = LabelFilter.Operator.entries.filterNot { it.sign in listOf("<", "<=", ">", ">=") }

        val possible = LabelFilter.Operator.entries.filter { variables.canHave(LabelFilter("a", it, listOf("1"))) }

        assertEquals(expected, possible)
    }

    private fun matches() =
        http.requests
            .asSequence()
            .flatMap { it.query }
            .filter { it.first == "match[]" }
            .map { it.second }
            .toList()

    private fun scopeOf(
        vararg expressions: String,
        filters: List<LabelFilter> = emptyList(),
    ) = SourceVariables.Scope(
        source = "prometheus",
        expressions = expressions.toList(),
        filters = filters,
        range = TimeRange(start = Instant.EPOCH, end = Instant.ofEpochSecond(60)),
    )
}
