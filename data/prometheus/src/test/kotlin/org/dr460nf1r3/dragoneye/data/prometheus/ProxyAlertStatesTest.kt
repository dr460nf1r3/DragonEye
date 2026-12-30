package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStateRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStates
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

private const val DOWN_EXPRESSION = "up == 0"
private val START = Instant.parse("2026-12-26T12:00:00Z")
private val DOWN = mapOf("alertname" to "Down", "severity" to "critical", "job" to "node")
private val PANEL = PanelKey("1")

private const val RULES = """
{"status": "success", "data": {"groups": [{"name": "nodes", "file": "rules.yml", "interval": 15, "rules": [
  {"type": "alerting", "name": "Down", "query": "up == 0", "duration": 30, "labels": {"severity": "critical"}},
  {"type": "alerting", "name": "Fast (all)", "query": "up < 1", "duration": 0, "labels": {"severity": "critical"}}
]}, {"name": "slow", "file": "rules.yml", "interval": 120, "rules": [
  {"type": "alerting", "name": "Disk", "query": "node_disk_bytes == 0", "duration": 0,
   "labels": {"team": "{{ .Labels.team }}"}}
]}]}}
"""

class ProxyAlertStatesTest {
    private val clock = MovedClock(START.plusSeconds(300))
    private val states = mutableListOf<String>()
    private val starts = mutableListOf<String>()
    private val active = mutableListOf<Map<String, String>>()
    private val http =
        FakeAuthenticatedHttp { request ->
            val query = request.field("query")
            val body =
                when {
                    query == null -> RULES
                    request.path.endsWith("/query") -> vector(active)
                    "ALERTS_FOR_STATE" in query -> matrix(starts)
                    else -> matrix(states)
                }
            Outcome.Success(ApiResponse(200, body))
        }
    private val source =
        ProxyAlertStates(http = http, threads = ParserThreads(), clock = clock, owners = FakeProfileOwners())

    @Test
    fun `gives the pending and the firing period of each alert`() =
        runTest {
            states += series(DOWN + ("alertstate" to "pending"), 60 to 1.0, 75 to 1.0)
            states += series(DOWN + ("alertstate" to "firing"), 90 to 1.0, 105 to 1.0)
            starts += series(DOWN, 60 to active(52), 75 to active(52), 90 to active(52), 105 to active(52))

            assertEquals(
                listOf(
                    state(start = 52, end = 75, isFiring = false),
                    state(start = 82, end = 105, isFiring = true),
                ),
                read().byPanel[PANEL],
            )
        }

    @Test
    fun `a rule that fires at once has an exact start, and an alert that still fires is active until now`() =
        runTest {
            states +=
                series(DOWN + mapOf("alertname" to "Fast (all)", "alertstate" to "firing"), 285 to 1.0, 300 to 1.0)
            starts += series(DOWN + ("alertname" to "Fast (all)"), 285 to active(280), 300 to active(280))

            active += DOWN + mapOf("alertname" to "Fast (all)", "alertstate" to "firing", "__name__" to "ALERTS")

            val expected =
                state(start = 280, end = 300, isFiring = true)
                    .copy(name = "Fast (all)", expression = "up < 1", isActive = true)
            assertEquals(listOf(expected), read().byPanel[PANEL])
        }

    @Test
    fun `an alert that fired before the window has the end of its waiting time as its start`() =
        runTest {
            states += series(DOWN + ("alertstate" to "firing"), 0 to 1.0, 15 to 1.0)
            starts += series(DOWN, 0 to active(-86_400), 15 to active(-86_400))

            assertEquals(listOf(state(start = -86_370, end = 15, isFiring = true)), read().byPanel[PANEL])
        }

    @Test
    fun `the start of an alert before the window is unknown if nothing tells it`() =
        runTest {
            val unknown = state(start = 0, end = 15, isFiring = true).copy(isStartKnown = false)
            states += series(DOWN + ("alertstate" to "firing"), 0 to 1.0, 15 to 1.0)
            assertEquals("Without a time", listOf(unknown), read().byPanel[PANEL])

            starts += series(DOWN, 0 to active(-10), 15 to active(-10))
            assertEquals("The waiting time was shorter", listOf(unknown), read().byPanel[PANEL])

            states[0] = series(DOWN + ("alertstate" to "pending"), 0 to 1.0, 15 to 1.0)
            starts.clear()
            assertEquals("Pending", listOf(unknown.copy(isFiring = false)), read().byPanel[PANEL])
        }

    @Test
    fun `asks for the names of the rules that belong to a chart`() =
        runTest {
            read()

            assertTrue("A query changes something", http.requests.all { it.isRead })
            val asked = http.requests.mapNotNull { it.field("query") }.toSet()
            val names = """{alertname=~"Down|Fast \\(all\\)"}"""
            val firing = names.replace("}", newValue = """,alertstate="firing"}""")
            assertEquals(
                setOf(
                    "max_over_time(ALERTS$names[15s])",
                    "max_over_time(ALERTS_FOR_STATE$names[15s])",
                    "sort_desc(ALERTS$firing + 1 or ALERTS$names)",
                ),
                asked,
            )
            val request = http.requests.last { it.path.endsWith("/query_range") }
            assertEquals(
                listOf("1798286400", "1798286700", "15", "500"),
                listOf("start", "end", "step", "limit").map(request::field),
            )
            assertEquals(listOf("exclude_alerts" to "true"), http.requests.first().query)
        }

    @Test
    fun `a chart with fewer points than evaluations has a longer step`() =
        runTest {
            read(resolution = 45.seconds)

            assertEquals(setOf("45"), http.requests.mapNotNull { it.field("step") }.toSet())
        }

    @Test
    fun `does not ask for states if no rule belongs to a chart`() =
        runTest {
            assertEquals(AlertStates(emptyMap(), isIncomplete = false), read("node_load1"))
            assertEquals(1, http.requests.size)
        }

    @Test
    fun `drops an alert that the chart cannot show`() =
        runTest {
            states += series(DOWN + ("alertstate" to "firing"), 90 to 1.0)
            states += series(DOWN + mapOf("alertstate" to "firing", "job" to "api"), 90 to 1.0)

            val shown = read("""up{job="node"}""").byPanel.getValue(PANEL).single()

            assertEquals(mapOf("job" to "node"), shown.labels)
        }

    @Test
    fun `a series with another fixed label belongs to another rule of the same name`() =
        runTest {
            states += series(DOWN + mapOf("alertstate" to "firing", "severity" to "warning"), 90 to 1.0)

            assertEquals(emptyMap<PanelKey, Any>(), read().byPanel)
        }

    @Test
    fun `a label with a template can have each value`() =
        runTest {
            states += series(mapOf("alertname" to "Disk", "alertstate" to "firing", "team" to "db"), 240 to 1.0)

            val shown = read("node_disk_bytes").byPanel.getValue(PANEL).single()

            assertEquals(START.plusSeconds(240), shown.start)
            assertEquals(setOf("120"), http.requests.mapNotNull { it.field("step") }.toSet())
        }

    @Test
    fun `tells that the answer has as many series as the app reads`() =
        runTest {
            repeat(500) { states += series(DOWN + mapOf("alertstate" to "firing", "job" to "$it"), 90 to 1.0) }

            assertEquals(true, read().isIncomplete)
        }

    /** A server of an old version refuses the queries for the alerts that fire. */
    @Test
    fun `does not say since when an alert fires if its series is missing`() =
        runTest {
            repeat(500) { states += series(DOWN + mapOf("alertstate" to "pending", "job" to "$it"), 90 to 1.0) }
            active += DOWN + ("alertstate" to "firing")
            val answer = http.answer
            http.answer = { request ->
                if ("@ end()" in request.field("query").orEmpty()) {
                    Outcome.Failure(StackError.QueryFailed("parse error"))
                } else {
                    answer(request)
                }
            }

            val shown = read().byPanel.getValue(PANEL).single { it.isFiring }

            assertEquals(true to false, shown.isActive to shown.isStartKnown)
        }

    @Test
    fun `reads the rules again after a minute`() =
        runTest {
            read()
            clock.now += Duration.ofSeconds(59)
            read()
            assertEquals(1, ruleRequests())

            clock.now += Duration.ofSeconds(1)
            read()
            assertEquals(2, ruleRequests())
        }

    @Test
    fun `a failure of the rules is a failure of the alert states`() =
        runTest {
            http.answer = { Outcome.Failure(StackError.Unreachable) }

            assertEquals(Outcome.Failure(StackError.Unreachable), source.read(SAMPLE_PROFILE, requestOf("up")))
        }

    private fun ruleRequests() = http.requests.count { it.path.endsWith("/api/v1/rules") }

    private suspend fun read(
        expression: String = "up",
        resolution: kotlin.time.Duration = 1.seconds,
    ) = source.read(SAMPLE_PROFILE, requestOf(expression, resolution)).expectSuccess()

    private fun requestOf(
        expression: String,
        resolution: kotlin.time.Duration = 1.seconds,
    ) = AlertStateRequest(
        expressions = mapOf(PANEL to listOf(expression), PanelKey("2") to listOf("node_load1")),
        range = TimeRange(start = START, end = START.plusSeconds(300)),
        resolution = resolution,
    )

    private fun state(
        start: Long,
        end: Long,
        isFiring: Boolean,
    ) = ChartEvent.AlertState(
        start = START.plusSeconds(start),
        end = START.plusSeconds(end),
        name = "Down",
        severity = "critical",
        isFiring = isFiring,
        expression = DOWN_EXPRESSION,
    )
}

private fun ApiRequest.field(name: String) = (body as? RequestContent.Form)?.run { fields.toMap()[name] }

private fun active(seconds: Long) = START.plusSeconds(seconds).epochSecond.toDouble()

private fun matrix(series: List<String>) =
    """{"status": "success", "data": {"resultType": "matrix", "result": ${series.joinToString(
        prefix = "[",
        postfix = "]",
    )}}}"""

private fun vector(series: List<Map<String, String>>): String {
    val samples =
        series.joinToString { labels ->
            val metric = JsonObject(labels.mapValues { JsonPrimitive(it.value) })
            """{"metric": $metric, "value": [${START.epochSecond + 300}, "1"]}"""
        }
    return """{"status": "success", "data": {"resultType": "vector", "result": [$samples]}}"""
}

private fun series(
    labels: Map<String, String>,
    vararg samples: Pair<Int, Double>,
): String =
    buildJsonObject {
        putJsonObject("metric") { labels.forEach { (name, value) -> put(name, value) } }
        putJsonArray("values") {
            samples.forEach { (offset, value) ->
                add(
                    buildJsonArray {
                        add(JsonPrimitive(START.epochSecond + offset))
                        add(JsonPrimitive(value.toString()))
                    },
                )
            }
        }
    }.toString()
