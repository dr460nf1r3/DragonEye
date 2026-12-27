package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.stack.StackAlert
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** Alertmanager is the real one, and the relay runs behind the reverse proxy. */
class RelayStackTest {
    private val alert = StackAlert()
    private val clock = Clock.systemUTC()
    private val token by lazy { "Bearer ${TestStack.relayToken}" }

    @After
    fun resolve() {
        alert.resolve()
    }

    @Test
    fun `an alert is in the history while it fires and after its end`() =
        runTest {
            val (open, closed) = occurrencesBeforeAndAfterEnd()

            assertEquals(open.copy(resolvedAt = closed.resolvedAt, notifiedAt = closed.notifiedAt), closed)
        }

    /** Alertmanager sends no notification here, so the relay can only know it from the comparison. */
    @Test
    fun `a silenced alert is in the history with its end`() =
        runTest {
            silence()
            val (open, closed) = occurrencesBeforeAndAfterEnd()

            assertEquals(open.id, closed.id)
        }

    @Test
    fun `the history needs the access token`() {
        val logins = listOf(StackUser.DRAGON.authorization(), "Bearer ${TestStack.serviceToken}")
        val headers = listOf(null, "${token}0") + logins

        assertEquals(headers.map { 401 }, headers.map { send(path = HistoryQuery.PATH, header = it).code })
        assertEquals(200, send(path = HistoryQuery.PATH, header = token).code)
    }

    @Test
    fun `the app cannot write to the history`() {
        assertEquals(401, send(path = "/api/v1/webhook/alertmanager", header = token).code)
    }

    private suspend fun occurrencesBeforeAndAfterEnd(): Pair<AlertOccurrence, AlertOccurrence> {
        alert.fire()
        val open = eventually(read = { occurrence() }) { true }
        assertNull(open.resolvedAt)

        alert.resolve()
        return open to eventually(read = { occurrence() }) { it.resolvedAt != null }
    }

    private fun silence() {
        val end = clock.instant() + Duration.ofMinutes(2)
        val matcher = """{"name": "alertname", "value": "${alert.name}", "isRegex": false}"""
        val times = """"startsAt": "${Instant.EPOCH}", "endsAt": "$end""""
        val body = """{"matchers": [$matcher], $times, "createdBy": "Test", "comment": "Test"}"""
        val answer = Request.Builder().url("http://127.0.0.1:9093/api/v2/silences").answerTo(body)
        assertEquals(200, answer.code)
    }

    private fun occurrence() =
        Json
            .decodeFromString<HistoryPage>(send(path = HistoryQuery.PATH, header = token).body)
            .occurrences
            .singleOrNull()

    private fun send(
        path: String,
        header: String?,
    ): Answer {
        val now = clock.instant()
        val range = TimeRange(start = now - Duration.ofHours(1), end = now)
        val matcher = LabelMatcher(name = "alertname", value = alert.name, operation = LabelMatcher.Operation.EQUALS)
        val query = Json.encodeToString(HistoryQuery(range, matchers = listOf(matcher)))
        val request = Request.Builder().url(TestStack.relayUrl + path)
        header?.let { request.header(name = "Authorization", value = it) }
        return request.answerTo(query)
    }

    private fun Request.Builder.answerTo(body: String): Answer {
        val request = post(body.toRequestBody("application/json".toMediaType())).build()
        return TestStack
            .client()
            .newCall(request)
            .execute()
            .use { Answer(it.code, it.body.string()) }
    }

    private data class Answer(
        val code: Int,
        val body: String,
    )
}
