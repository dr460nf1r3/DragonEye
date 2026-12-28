package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class ProxyLabelQueriesTest {
    private val jobs = listOf("alertmanager", "grafana", "missing", "node", "prometheus")
    private val http = FakeAuthenticatedHttp { answer("label-values") }
    private val queries = ProxyLabelQueries(http, ParserThreads())

    // A range that ends between two seconds must not lose the samples of the last one.
    private val range = TimeRange(start = Instant.ofEpochMilli(60_500), end = Instant.ofEpochMilli(120_500))
    private val period = listOf("start" to "60", "end" to "121")

    @Test
    fun `asks for the values of a label`() =
        runTest {
            val values =
                queries
                    .values(
                        profile = SAMPLE_PROFILE,
                        source = "prom/1",
                        label = "job",
                        matches = listOf("""up{a="b"}"""),
                        range = range,
                    )

            assertEquals(Outcome.Success(jobs), values)
            val path = "/api/datasources/proxy/uid/prom%2F1/api/v1/label/job/values"
            assertEquals(ApiRequest(Method.GET, path, period + ("match[]" to """up{a="b"}""")), http.requests.single())
        }

    @Test
    fun `asks for the names of the labels`() =
        runTest {
            assertEquals(Outcome.Success(jobs), names(matches = emptyList()))

            assertEquals(ApiRequest(Method.GET, "$API/labels", period), http.requests.single())
        }

    @Test
    fun `asks for the series of the time range`() =
        runTest {
            http.answer = { answer("series") }

            val series = queries.series(profile = SAMPLE_PROFILE, source = SOURCE, match = "up", range = range)

            val query = period + ("match[]" to "up")
            assertEquals(ApiRequest(Method.GET, "$API/series", query), http.requests.single())
            val texts = (series as Outcome.Success).value
            assertEquals("""up{instance="127.0.0.1:9100",job="node"}""", texts.last())
        }

    @Test
    fun `finds the metrics with a regular expression`() =
        runTest {
            assertEquals(Outcome.Success(jobs), metrics(SOURCE, pattern = "node_.*"))

            val query = period + ("match[]" to "{__name__=~\"node_.*\"}")
            assertEquals(ApiRequest(Method.GET, "$API/label/__name__/values", query), http.requests.single())
        }

    /** An expression that names many targets can be longer than the address that a reverse proxy accepts. */
    @Test
    fun `sends the expression of a query result in the body`() =
        runTest {
            http.answer = { answer("result-vector") }

            val texts = result("up")

            val body = RequestContent.Form(listOf("query" to "up", "time" to "61"))
            val request = ApiRequest(method = Method.POST, path = "$API/query", body = body, isRead = true)
            assertEquals(request, http.requests.single())
            assertEquals(
                jobs.toSet(),
                (texts as Outcome.Success).value.map { it.substringAfter("job=\"").substringBefore('"') }.toSet(),
            )
        }

    @Test
    fun `gives the error of Prometheus and of the connection`() =
        runTest {
            http.answer = { answer("error", status = 400) }
            val message = "invalid parameter \"query\": 1:5: parse error: unclosed left parenthesis"
            val expected = Outcome.Failure(StackError.Server(400, message))
            assertEquals(expected, result("sum("))
            assertEquals(expected, names(matches = listOf("up{")))

            http.answer = { Outcome.Failure(StackError.NotFound) }
            assertEquals(
                Outcome.Failure(StackError.NotFound),
                metrics("nope", pattern = ".*"),
            )
        }

    private suspend fun names(matches: List<String>) =
        queries.names(profile = SAMPLE_PROFILE, source = SOURCE, matches = matches, range = range)

    private suspend fun metrics(
        source: String,
        pattern: String,
    ) = queries.metrics(profile = SAMPLE_PROFILE, source = source, pattern = pattern, range = range)

    private suspend fun result(expression: String) =
        queries
            .result(
                profile = SAMPLE_PROFILE,
                source = SOURCE,
                expression = expression,
                at = Instant.ofEpochMilli(60_250),
            )

    private fun answer(
        fixture: String,
        status: Int = 200,
    ) = Outcome.Success(ApiResponse(status, recorded(fixture)))

    private companion object {
        const val SOURCE = "prometheus"
        const val API = "/api/datasources/proxy/uid/prometheus/api/v1"
    }
}
