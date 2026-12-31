package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.StreamEnd
import org.dr460nf1r3.dragoneye.core.auth.StreamEvent
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogTail
import org.dr460nf1r3.dragoneye.core.logs.TailEnd
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedStream
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.assertParsedApart
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

private const val SELECTOR = """{job="node"}"""
private const val API = "/api/datasources/proxy/uid/loki%2F1/loki/api/v1"

class ProxyLogSourceTest {
    private val http = FakeAuthenticatedHttp { answer("lines.json") }
    private val stream = FakeAuthenticatedStream()
    private val source = ProxyLogSource(http, stream, ParserThreads())
    private val range =
        TimeRange(
            start = Instant.parse("2026-12-01T12:00:00.000000001Z"),
            end = Instant.parse("2026-12-01T13:00:00.123456789Z"),
        )

    @Test
    fun `asks for the newest lines of the range`() =
        runTest {
            val page = page(limit = 500).expectSuccess()

            assertEquals(listOf(6, 500), listOf(page.lines.size, page.limit))
            val query = listOf("query" to SELECTOR, "limit" to "500", "direction" to "backward")
            assertEquals(listOf(request("query_range", query)), http.requests)
        }

    @Test
    fun `asks for the oldest lines of the range, and gives the newest of them first`() =
        runTest {
            val newest = page(limit = 500).expectSuccess()

            val oldest = page(limit = 500, LogQuery.Direction.FORWARD).expectSuccess()

            assertEquals(newest.lines.map { it.time }, oldest.lines.map { it.time })
            assertEquals(
                "forward",
                http.requests
                    .last()
                    .query
                    .toMap()["direction"],
            )
        }

    @Test
    fun `asks for the names and the values of the labels, with and without a selector`() =
        runTest {
            http.answer = { answer("label-names.json") }
            val names = Outcome.Success(listOf("instance", "job", "level", "service_name"))

            assertEquals(names, labelNames(selector = null))
            assertEquals(names, labelNames(SELECTOR))
            assertEquals(names, labelValues(label = "a/b", selector = null))
            assertEquals(names, labelValues(label = "level", selector = SELECTOR))

            val expected =
                listOf(
                    request("labels"),
                    request("labels", listOf("query" to SELECTOR)),
                    request("label/a%2Fb/values"),
                    request("label/level/values", listOf("query" to SELECTOR)),
                )
            assertEquals(expected, http.requests)
        }

    @Test
    fun `uses the maximum that Loki names`() =
        runTest {
            http.answer = { if (it.limit() > 5_000) answer("limit.txt", status = 400) else answer("lines.json") }

            assertEquals(5_000, page(limit = 5_001).expectSuccess().limit)
            assertEquals(listOf(5_001, 5_000), http.requests.map { it.limit() })
        }

    /** The text of the refusal can be in a query too, so a maximum that is not smaller has no meaning. */
    @Test
    fun `asks one more time at most, and only for a smaller limit`() =
        runTest {
            http.answer = { answer("limit.txt", status = 400) }
            val refused = Outcome.Failure(StackError.QueryFailed(recorded("limit.txt").trim()))

            assertEquals(refused, page(limit = 5_001))
            assertEquals(2, http.requests.size)
            assertEquals(refused, page(limit = 5_000))
            assertEquals(3, http.requests.size)
        }

    @Test
    fun `gives the error of the query and of the connection after one request`() =
        runTest {
            val errors = listOf(StackError.Unreachable, StackError.Forbidden("no access"), StackError.Server(504, null))
            errors.map { Outcome.Failure(it) }.forEach { failure ->
                http.answer = { failure }
                assertEquals(failure, page(limit = 500))
                assertEquals(failure, labelNames(selector = null))
            }
            http.answer = { answer("syntax-error.txt", status = 400) }
            assertEquals(
                Outcome.Failure(StackError.QueryFailed(recorded("syntax-error.txt").trim())),
                page(limit = 500),
            )

            assertEquals(2 * errors.size + 1, http.requests.size)
        }

    @Test
    fun `a tail starts at the time with all nanoseconds and ends with the reason of the server`() =
        runTest {
            val closed = StreamEnd.Closed(code = 1011, reason = "reached tail max duration limit")
            stream.events = listOf(StreamEvent.Open, StreamEvent.Message("{}"), StreamEvent.Ended(closed))

            val parts = tail()

            val expected = listOf(LogTail.Open, LogTail.Lines(emptyList()), LogTail.Ended(TailEnd.TimeIsUp))
            assertEquals(expected, parts.toList())
            val query = listOf("query" to SELECTOR, "start" to range.start.toString())
            val sent = request("tail").copy(query = query)
            assertEquals(listOf(sent), stream.requests)
        }

    /** Without the end, the app waits for lines that it cannot read. */
    @Test
    fun `a message that is not from Loki ends the tail`() =
        runTest {
            stream.events = listOf(StreamEvent.Open, StreamEvent.Message("<html>"), StreamEvent.Message("{}"))

            val parts = tail()

            val end = LogTail.Ended(TailEnd.Failed(StackError.Malformed("The message is not the one of the Loki API")))
            assertEquals(listOf(LogTail.Open, end), parts.toList())
        }

    @Test
    fun `no answer blocks the thread of the caller`() {
        assertParsedApart { http, threads ->
            val source = ProxyLogSource(http, stream, threads)
            source.lines(SAMPLE_PROFILE, query(limit = 500)).single()
            source.labelNames(SAMPLE_PROFILE, source = "loki", range = range)
        }
    }

    private suspend fun page(
        limit: Int,
        direction: LogQuery.Direction = LogQuery.Direction.BACKWARD,
    ): Outcome<LogPage> = source.lines(SAMPLE_PROFILE, query(limit).copy(direction = direction)).single()

    private fun tail() =
        source.tail(profile = SAMPLE_PROFILE, source = "loki/1", expression = SELECTOR, since = range.start)

    private suspend fun labelNames(selector: String?) =
        source.labelNames(profile = SAMPLE_PROFILE, source = "loki/1", range = range, selector = selector)

    private suspend fun labelValues(
        label: String,
        selector: String?,
    ) = source.labelValues(
        profile = SAMPLE_PROFILE,
        source = "loki/1",
        label = label,
        range = range,
        selector = selector,
    )

    private fun query(limit: Int) = LogQuery(source = "loki/1", expression = SELECTOR, range = range, limit = limit)

    private fun request(
        endpoint: String,
        query: List<Pair<String, String>> = emptyList(),
    ) = ApiRequest(
        method = ApiRequest.Method.GET,
        path = "$API/$endpoint",
        query = listOf("start" to range.start.toString(), "end" to range.end.toString()) + query,
        headers = mapOf("X-Loki-Response-Encoding-Flags" to "categorize-labels"),
    )

    private fun ApiRequest.limit(): Int = query.toMap().getValue("limit").toInt()

    private fun answer(
        name: String,
        status: Int = 200,
    ) = Outcome.Success(ApiResponse(status, recorded(name)))
}
