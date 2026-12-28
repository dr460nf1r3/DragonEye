package org.dr460nf1r3.dragoneye.data.relay

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class HttpRelayStatusSourceTest {
    private val profile = SAMPLE_PROFILE.copy(relayUrl = "https://relay.example.org")
    private var answer: Outcome<ApiResponse> = answer("{}")
    private val http = FakeAuthenticatedHttp { answer }
    private val source = HttpRelayStatusSource(FakeRelayHttp(http))

    @Test
    fun `reads the status, also of a relay that is newer than the app`() =
        runTest {
            answer = answer("""{"version":"0.3.0","startedAt":"2026-12-27T08:00:00Z","new":1}""")

            val status = source.status(profile)

            assertEquals(Outcome.Success(RelayStatus("0.3.0", Instant.parse("2026-12-27T08:00:00Z"))), status)
            assertEquals(ApiRequest(ApiRequest.Method.GET, "/api/v1/status"), http.requests.single())
        }

    @Test
    fun `an answer that is not a status is malformed`() =
        runTest {
            listOf("<html>", """{"version":"1","startedAt":"yesterday"}""", "{}").forEach { body ->
                answer = answer(body)

                val error = (source.status(profile) as Outcome.Failure).error
                assertTrue("$body: $error", error is StackError.Malformed)
            }
        }

    @Test
    fun `an older relay has no status`() =
        runTest {
            answer = Outcome.Failure(StackError.NotFound)

            assertEquals(Outcome.Failure(StackError.NotFound), source.status(profile))
        }

    private fun answer(body: String) = Outcome.Success(ApiResponse(200, body))
}
