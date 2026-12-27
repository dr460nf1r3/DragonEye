package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class GrafanaPanelQueriesTest {
    private val http = FakeAuthenticatedHttp { answer(recorded("query-one-broken"), status = 400) }
    private val queries = GrafanaPanelQueries(http, ParserThreads())

    @Test
    fun `sends the resolved query and keeps the options that the app does not know`() =
        runTest {
            val model =
                $$"""
                {"refId": "Good", "expr": "up{job=\"$job\"}", "legendFormat": "$job", "exemplar": true,
                                "datasource": {"type": "prometheus", "uid": "${source}"}, "editorMode": "code", "interval": "$step"}
                """.trimIndent()

            queries.run(SAMPLE_PROFILE, request(target("Good", model = model))).value()

            val expected =
                """
                {"queries": [{"refId": "Good", "expr": "up", "legendFormat": "", "exemplar": false,
                                "datasource": {"uid": "prometheus"}, "editorMode": "code", "interval": "1m", "instant": false,
                                "range": true, "format": "time_series", "intervalMs": 15000, "maxDataPoints": 300, "utcOffsetSec": 32400}],
                                "from": "1000", "to": "61000"}
                """.trimIndent()
            val sent = http.requests.single()
            assertEquals(ApiRequest.Method.POST to "/api/ds/query", sent.method to sent.path)
            assertEquals(json(expected), json(sent.body.cast<RequestContent.Json>().text))
        }

    @Test
    fun `does not add Prometheus options to a query without an expression`() =
        runTest {
            val expression = target("B", model = $$"""{"type": "math", "expression": "$A * 2"}""")

            queries.run(SAMPLE_PROFILE, request(expression))

            val body =
                json(
                    http.requests
                        .single()
                        .body
                        .cast<RequestContent.Json>()
                        .text,
                )
            val expected = setOf("type", "expression", "refId", "datasource", "intervalMs", "maxDataPoints")
            assertEquals(expected, body.groups("queries").single().keys)
        }

    @Test
    fun `gives the frames of the good query and the error of the broken one`() =
        runTest {
            val data = queries.run(SAMPLE_PROFILE, request(target("Good"), target("Broken"))).value()

            assertEquals(listOf("Good"), data.frames.map { it.refId })
            assertEquals(setOf("Broken"), data.errors.keys)
        }

    /** Grafana refuses a request without a query, and a text panel has none. */
    @Test
    fun `sends nothing for a panel without a query`() =
        runTest {
            assertEquals(PanelData(emptyList(), emptyMap()), queries.run(SAMPLE_PROFILE, request()).value())
            assertTrue(http.requests.isEmpty())
        }

    @Test
    fun `gives the error of the connection`() =
        runTest {
            http.answer = { Outcome.Failure(StackError.Unreachable) }

            val outcome = queries.run(SAMPLE_PROFILE, request(target("A")))

            assertEquals(Outcome.Failure(StackError.Unreachable), outcome)
        }

    private fun request(vararg targets: Target) =
        PanelRequest(
            targets = targets.toList(),
            range = TimeRange(start = Instant.ofEpochSecond(1), end = Instant.ofEpochSecond(61)),
            intervalMilliseconds = 15_000,
            maxDataPoints = 300,
            zone = ZoneId.of("Asia/Tokyo"),
        )

    private fun target(
        refId: String,
        model: String = """{"expr": "up"}""",
    ) = Target(
        refId = refId,
        sourceUid = "prometheus",
        expression = "up",
        legend = null,
        isInstant = false,
        isRange = true,
        format = "time_series",
        minStep = "1m",
        model = json(model),
    )
}
