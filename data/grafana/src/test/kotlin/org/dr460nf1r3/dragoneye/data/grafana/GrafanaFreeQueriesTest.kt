package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.FreeQuery
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant

class GrafanaFreeQueriesTest {
    private val http = FakeAuthenticatedHttp { answer(recorded("query-text")) }
    private val queries = GrafanaFreeQueries(http, ParserThreads())
    private val shop = source(uid = "shop", name = "Shop", type = "mysql")

    @Test
    fun `sends the query to its data source as a write, which the client never repeats`() =
        runTest {
            queries.run(SAMPLE_PROFILE, query("""{"rawSql": "SELECT 1", "expr": "up", "format": "table"}""")).value()

            val sent = http.requests.single()
            assertEquals(ApiRequest.Method.POST to "/api/ds/query", sent.method to sent.path)
            assertFalse("The client can repeat it", sent.isRead)
            val expected =
                """
                {"queries": [{"rawSql": "SELECT 1", "expr": "up", "format": "table", "refId": "A", "datasource": {"uid": "shop"},
                              "intervalMs": 1000, "maxDataPoints": 60}], "from": "1000", "to": "61000"}
                """.trimIndent()
            assertEquals(json(expected), json(sent.body.cast<RequestContent.Json>().text))
        }

    @Test
    fun `the query cannot name another data source`() =
        runTest {
            queries.run(SAMPLE_PROFILE, query("""{"datasource": {"uid": "web"}, "refId": "B"}""")).value()

            val body =
                http.requests
                    .single()
                    .body
                    .cast<RequestContent.Json>()
                    .text
            val sent = json(body).groups("queries").single()
            assertEquals("shop" to "A", sent.group("datasource").text("uid") to sent.text("refId"))
            assertThrows(IllegalArgumentException::class.java) {
                query("{}").copy(source = source(uid = "web", name = "Web", type = "yesoreyeram-infinity-datasource"))
            }
        }

    /** The labels are in columns then, and the rows of several series are different. */
    @Test
    fun `the series of Prometheus are one table`() =
        runTest {
            http.answer = { answer(recorded("query-series").replace(oldValue = "\"First\"", newValue = "\"A\"")) }
            val metrics = source(uid = "metrics", name = "Metrics", type = "prometheus")

            val frames = queries.run(SAMPLE_PROFILE, query("""{"expr": "up"}""").copy(source = metrics)).value().frames

            assertEquals(listOf("Time", "__name__", "instance", "job", "Value"), frames.single().fields.map { it.name })
        }

    @Test
    fun `an answer that nobody can read is as good as a lost one`() =
        runTest {
            http.answer = { answer("<html>") }
            assertEquals(Outcome.Failure(StackError.AnswerLost), queries.run(SAMPLE_PROFILE, query("{}")))

            http.answer = { answer("""{"message": "bad query"}""", status = 400) }
            assertEquals(Outcome.Failure(StackError.QueryFailed("bad query")), queries.run(SAMPLE_PROFILE, query("{}")))
        }

    private fun query(model: String) =
        FreeQuery(
            source = shop,
            model = json(model),
            range = TimeRange(start = Instant.ofEpochSecond(1), end = Instant.ofEpochSecond(61)),
            intervalMilliseconds = 1_000,
            maxDataPoints = 60,
        )
}
