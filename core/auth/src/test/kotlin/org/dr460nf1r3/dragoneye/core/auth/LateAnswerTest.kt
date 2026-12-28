package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import mockwebserver3.MockResponse
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.net.HttpURLConnection.HTTP_BAD_GATEWAY
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import java.net.HttpURLConnection.HTTP_NOT_FOUND

private const val PATH = "/api/ds/query"
private const val GRAFANA_PATH = "/grafana$PATH"

/** The user can sign out or change the profile while a request is on its way. */
class LateAnswerTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val app by lazy { TestApp(stack) }
    private val query = ApiRequest(ApiRequest.Method.POST, PATH, isRead = true)

    @Test
    fun `an answer for a user who signed out is not given to the app`() {
        val answer = sendAndMeanwhile(query) { app.sessions.signOut(stack.profile.id) }

        assertEquals(Outcome.Failure(StackError.SignedOut), answer)
    }

    @Test
    fun `an answer for the user before is not given to the next one`() {
        assertEquals(Outcome.Failure(StackError.SignedOut), sendAndMeanwhile(query) { signInAsOther() })
    }

    /** The app deletes what it keeps after a refusal, and the next user has other rights. */
    @Test
    fun `a refusal and an outage for the user before are not given to the next one`() {
        listOf(HTTP_FORBIDDEN, HTTP_NOT_FOUND, HTTP_BAD_GATEWAY).forEach { status ->
            val answer = sendAndMeanwhile(query, MockResponse(code = status)) { signInAsOther("$status") }

            assertEquals("$status", Outcome.Failure(StackError.SignedOut), answer)
        }
    }

    @Test
    fun `an answer of the Grafana before is not given to the app`() {
        val moved = stack.profile.copy(grafanaUrl = "${stack.base}/other")
        val answer = sendAndMeanwhile(query) { app.signIn(moved) }

        assertEquals(Outcome.Failure(StackError.SignedOut), answer)
    }

    /** The server made the change, so an error would be wrong. */
    @Test
    fun `the answer of a write is always given`() {
        val answer = sendAndMeanwhile(query.copy(isRead = false)) { app.sessions.signOut(stack.profile.id) }

        assertTrue("$answer", answer is Outcome.Success)
    }

    private suspend fun signInAsOther(name: String = "other") {
        app.sessions.signOut(stack.profile.id)
        stack.metadata = mapOf("userinfo_endpoint" to null)
        stack.identityClaims = mapOf("preferred_username" to JsonPrimitive(name))
        app.signIn()
    }

    private fun sendAndMeanwhile(
        request: ApiRequest,
        late: MockResponse? = null,
        act: suspend () -> Unit,
    ): Outcome<ApiResponse> =
        runBlocking {
            app.signIn()
            val gate = Gate(GRAFANA_PATH)
            stack.override =
                { sent -> gate.hold(sent) ?: late.takeIf { sent.url.encodedPath == GRAFANA_PATH } }
            val call = async { app.http.send(stack.profile, request) }
            gate.awaitRequest()
            act()
            gate.open()
            call.await()
        }
}
