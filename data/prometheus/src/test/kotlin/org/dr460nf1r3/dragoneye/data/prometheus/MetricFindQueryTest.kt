package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/**
 * Ported from `packages/grafana-prometheus/src/metric_find_query.test.ts` of the Prometheus plugin 13.2.5 for
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
class MetricFindQueryTest {
    private val http = FakeAuthenticatedHttp { Outcome.Success(ApiResponse(200, """{"data": []}""")) }
    private val variables = PrometheusVariables(http, ParserThreads())
    private val range = TimeRange(start = Instant.ofEpochSecond(60), end = Instant.ofEpochSecond(120))

    @Test
    fun `asks for what each function names`() =
        runTest {
            val expected =
                mapOf(
                    "label_names()" to ("labels" to null),
                    "label_names(metric_name) " to ("labels" to """{__name__=~".*metric_name.*"}"""),
                    "label_values(label1)" to ("label/label1/values" to null),
                    "label_values({}, label1)" to ("label/label1/values" to null),
                    """label_values(metric{label="a, b"}, label1)""" to
                        ("label/label1/values" to """metric{label="a, b"}"""),
                    "label_values(metric,instance.test)" to ("label/instance.test/values" to "metric"),
                    "label_values(utf8.metric,label)" to ("label/label/values" to "utf8.metric"),
                    "metrics(.*metric.*)" to ("label/__name__/values" to """{__name__=~".*metric.*"}"""),
                    """metric{label="value"}""" to ("series" to """metric{label="value"}"""),
                )

            val actual =
                expected.mapValues { (query, _) ->
                    http.requests.clear()
                    ask(query)
                    val request = http.requests.single()
                    request.path.substringAfter("/api/v1/") to request.query.toMap()["match[]"]
                }

            assertEquals(expected, actual)
        }

    @Test
    fun `gives the text of a scalar and of each sample`() =
        runTest {
            val sample = """{"__name__": "metric", "job": "testjob"}"""
            val expected =
                mapOf(
                    """"scalar", "result": [1443454528.0, "2"]""" to listOf("2"),
                    """"vector", "result": [{"metric": $sample, "value": [1443454528.0, "3846"]}]""" to
                        listOf("""metric{job="testjob"} 3846 1443454528000"""),
                )

            expected.forEach { (data, texts) ->
                answer("""{"data": {"resultType": $data}}""")
                assertEquals(
                    Outcome.Success(texts.map { VariableOption(it, it) }),
                    ask("query_result(sum(rate(x[5m])))"),
                )
            }
            val body = RequestContent.Form(listOf("query" to "sum(rate(x[5m]))", "time" to "120"))
            assertEquals(body, http.requests.last().body)
        }

    @Test
    fun `fails for a result of another type`() =
        runTest {
            answer("""{"data": {"resultType": "unknown"}}""")

            val error = (ask("query_result(metric)") as? Outcome.Failure)?.error

            assertTrue("Another error", error is StackError.Malformed)
        }

    @Test
    fun `gives the series with their name and labels`() =
        runTest {
            answer("""{"data": [{"__name__": "up", "instance": "127.0.0.1:1234", "job": "job1"}]}""")

            val text = """up{instance="127.0.0.1:1234",job="job1"}"""
            assertEquals(Outcome.Success(listOf(VariableOption(text, text))), ask("up{job=\"job1\"}"))
        }

    @Test
    fun `the labels of the metrics with a text have no name of the metric`() =
        runTest {
            answer("""{"data": ["__name__", "job"]}""")

            assertEquals(Outcome.Success(listOf(VariableOption("job", "job"))), ask("label_names(up)"))
            assertEquals(2, (ask("label_names()") as Outcome.Success).value.size)
        }

    @Test
    fun `a function without its argument gives nothing`() =
        runTest {
            listOf("label_values()", "metrics()", "query_result()").forEach { query ->
                assertEquals(Outcome.Success(emptyList<VariableOption>()), ask(query))
            }
            assertEquals(emptyList<ApiRequest>(), http.requests)
        }

    private fun answer(json: String) {
        http.answer = { Outcome.Success(ApiResponse(200, json)) }
    }

    private suspend fun ask(text: String) =
        variables.options(
            SAMPLE_PROFILE,
            SourceVariables.Query(source = "prometheus", text = text, fields = emptyMap(), range = range),
        )
}
