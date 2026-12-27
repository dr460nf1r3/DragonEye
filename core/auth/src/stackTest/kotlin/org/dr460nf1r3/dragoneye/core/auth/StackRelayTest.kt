package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Test

/** The relay of the test stack accepts the token that the app sends, without a login of Grafana. */
class StackRelayTest {
    private val device = StackDevice()
    private val range = """{"start": "2026-01-01T00:00:00Z", "end": "2026-01-02T00:00:00Z"}"""
    private val query =
        ApiRequest(
            method = ApiRequest.Method.POST,
            path = "/api/v1/history/query",
            body = RequestContent.Json("""{"range": $range}"""),
        )

    @Test
    fun `reads the history with the token of the relay`() =
        runTest {
            device.relayTokens.save(device.profile, TestStack.relayToken)

            val expected = ApiResponse(200, """{"occurrences":[],"next":null}""")
            assertEquals(Outcome.Success(expected), device.relayHttp.send(device.profile, query))
        }

    @Test
    fun `the relay refuses another token`() =
        runTest {
            device.relayTokens.save(device.profile, TestStack.serviceToken)

            val refusal = StackError.Forbidden("This is not the token of the relay")
            assertEquals(Outcome.Failure(refusal), device.relayHttp.send(device.profile, query))
        }
}
