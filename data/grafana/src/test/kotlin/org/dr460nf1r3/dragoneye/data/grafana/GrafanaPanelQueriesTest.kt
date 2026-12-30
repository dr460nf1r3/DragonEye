package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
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
            assertTrue("The query changes something", sent.isRead)
            assertEquals(json(expected), json(sent.body.cast<RequestContent.Json>().text))
        }

    /** `queryType` decides in the Loki plugin, and an old query has only `instant`. */
    @Test
    fun `sends the options of Loki and none of Prometheus`() =
        runTest {
            val model =
                $$"""
                {"refId": "A", "expr": "{job=\"$job\"}", "queryType": "stream", "maxLines": null, "direction": "forward",
                                "datasource": {"type": "loki", "uid": "${source}"}, "step": "$step"}
                """.trimIndent()
            val target = target("A", model = model).copy(sourceUid = "loki", loki = LokiOptions(maxLines = 40))

            queries.run(SAMPLE_PROFILE, request(target))

            val expected =
                """
                {"refId": "A", "expr": "up", "queryType": "range", "maxLines": 40, "direction": "forward",
                                "datasource": {"uid": "loki"}, "step": "1m", "legendFormat": "", "intervalMs": 15000,
                                "maxDataPoints": 300}
                """.trimIndent()
            assertEquals(json(expected), sentQuery())
            http.requests.clear()
            queries.run(SAMPLE_PROFILE, request(target.copy(isInstant = true, isRange = false, minStep = null)))
            assertEquals(listOf("instant", null), sentQuery().run { listOf(text("queryType"), text("step")) })
        }

    @Test
    fun `Loki does not get the legend that it does not know`() =
        runTest {
            val target = target("A").copy(legend = "__auto", loki = LokiOptions(maxLines = 40))

            queries.run(SAMPLE_PROFILE, request(target))
            assertEquals("", sentQuery().text("legendFormat"))
            http.requests.clear()
            queries.run(SAMPLE_PROFILE, request(target.copy(legend = "{{job}}")))
            assertEquals("{{job}}", sentQuery().text("legendFormat"))
        }

    @Test
    fun `sends the labels of the groups`() =
        runTest {
            queries.run(SAMPLE_PROFILE, request(target("A", model = "{}").copy(groups = listOf("job", "zone"))))

            assertEquals(json("""{"keys": ["job", "zone"]}""")["keys"], sentQuery()["groupByKeys"])
        }

    @Test
    fun `does not add Prometheus options to a query of another data source`() =
        runTest {
            val other = target("B", model = """{"type": "math", "expression": "2"}""")

            queries.run(SAMPLE_PROFILE, request(other))

            val expected = setOf("type", "expression", "refId", "datasource", "intervalMs", "maxDataPoints")
            assertEquals(expected, sentQuery().keys)
        }

    /** The options of an expression depend on its type, and Grafana sends all of them. */
    @Test
    fun `sends the resolved expression with all its options`() =
        runTest {
            val model =
                $$"""
                {"refId": "B", "type": "resample", "expression": "$A", "window": "$__interval", "upsampler": "pad",
                                "datasource": {"type": "__expr__", "uid": "${DS_EXPRESSION}"}, "settings": {"mode": "dropNN"}}
                """.trimIndent()
            val target =
                target("B", model = model).copy(sourceUid = "__expr__", expression = "A", resampleWindow = "15s")

            queries.run(SAMPLE_PROFILE, request(target))

            val expected =
                """
                {"refId": "B", "type": "resample", "expression": "A", "window": "15s", "upsampler": "pad",
                                "datasource": {"uid": "__expr__"}, "settings": {"mode": "dropNN"}, "intervalMs": 15000,
                                "maxDataPoints": 300}
                """.trimIndent()
            assertEquals(json(expected), sentQuery())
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

    private fun sentQuery() =
        json(
            http.requests
                .single()
                .body
                .cast<RequestContent.Json>()
                .text,
        ).groups("queries").single()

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
