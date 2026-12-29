package org.dr460nf1r3.dragoneye.data.relay

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class RelayAlertHistoryTest {
    private val profile = SAMPLE_PROFILE.copy(relayUrl = "https://relay.example.org")
    private val range =
        TimeRange(start = Instant.parse("2026-12-27T00:00:00Z"), end = Instant.parse("2026-12-28T00:00:00Z"))
    private val query =
        HistoryQuery(range, matchers = listOf(LabelMatcher(name = "alertname", value = "Recorded")), limit = 1)

    /**
     * The relay of the test stack gave this answer. To record it again, start `nix run .#stack`, post an alert with the
     * name `Recorded` and the instance `a` to `http://127.0.0.1:9093/api/v2/alerts`, and resolve it. Then save the
     * answer to the `curl` command in the section "Alert history" of `docs/src/content/docs/development.md`.
     */
    @Test
    fun `reads a page of the relay`() =
        runTest {
            val recorded = checkNotNull(javaClass.getResource("/history.json")).readText()

            val page = find(recorded).expectSuccess()

            val occurrence = page.occurrences.single()
            assertEquals("Recorded", occurrence.labels["alertname"])
            assertEquals(Fingerprint("132905c2712edc7a"), occurrence.fingerprint)
            assertEquals(Instant.parse("2026-12-27T09:08:49.291Z"), occurrence.startedAt)
            assertEquals(Instant.parse("2026-12-27T09:09:31Z"), occurrence.resolvedAt)
            assertNull(page.next)
        }

    @Test
    fun `sends the query to the history of the relay`() =
        runTest {
            val http = FakeAuthenticatedHttp { Outcome.Success(ApiResponse(200, EMPTY)) }

            RelayAlertHistory(FakeRelayHttp(http), ParserThreads()).find(profile, query)

            val request = http.requests.single()
            assertEquals(ApiRequest.Method.POST to "/api/v1/history/query", request.method to request.path)
            assertTrue("The query changes something", request.isRead)
            assertEquals(emptyList<Pair<String, String>>(), request.query)
            val body = checkNotNull(request.body) as RequestContent.Json
            assertEquals(query, Json.decodeFromString<HistoryQuery>(body.text))
        }

    @Test
    fun `a newer relay can add a field`() =
        runTest {
            assertEquals(Outcome.Success(HistoryPage(emptyList(), next = 7)), find(NEWER))
        }

    @Test
    fun `an answer that is not a page is malformed`() =
        runTest {
            val wrongTime = EMPTY.replace(oldValue = "[]", newValue = OCCURRENCE_WITH_WRONG_TIME)

            listOf("<html>", "", """{"status":"ok"}""", wrongTime).forEach { body ->
                assertTrue(body, (find(body) as? Outcome.Failure)?.error is StackError.Malformed)
            }
        }

    @Test
    fun `gives the reason why the relay refuses a query`() =
        runTest {
            assertEquals(
                Outcome.Failure(StackError.Server(400, "The limit is wrong")),
                find("""{"message":"The limit is wrong"}""", status = 400),
            )
            assertEquals(Outcome.Failure(StackError.Server(400, null)), find("<html>", status = 400))
            assertEquals(Outcome.Failure(StackError.Server(400, null)), find("""{"message":[]}""", status = 400))
        }

    @Test
    fun `gives the errors of the connection`() =
        runTest {
            listOf(StackError.NotFound, StackError.Forbidden("No token"), StackError.Unreachable).forEach { error ->
                val history =
                    RelayAlertHistory(FakeRelayHttp(FakeAuthenticatedHttp { Outcome.Failure(error) }), ParserThreads())

                assertEquals(Outcome.Failure(error), history.find(profile, query))
            }
        }

    private suspend fun find(
        body: String,
        status: Int = 200,
    ): Outcome<HistoryPage> {
        val http = FakeAuthenticatedHttp { Outcome.Success(ApiResponse(status, body)) }
        return RelayAlertHistory(FakeRelayHttp(http), ParserThreads()).find(profile, query)
    }

    private companion object {
        const val EMPTY = """{"occurrences":[],"next":null}"""
        const val NEWER = """{"occurrences":[],"next":7,"total":9}"""
        const val OCCURRENCE_WITH_WRONG_TIME =
            """[{"id":1,"fingerprint":"a","labels":{},"annotations":{},"startedAt":"today","resolvedAt":null,""" +
                """"notifiedAt":"today","generatorUrl":null}]"""
    }
}
