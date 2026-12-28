package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val PATH = "/api/ds/query"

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
        val answer =
            sendAndMeanwhile(query) {
                app.sessions.signOut(stack.profile.id)
                stack.metadata = mapOf("userinfo_endpoint" to null)
                stack.identityClaims = mapOf("preferred_username" to JsonPrimitive("other"))
                app.signIn()
            }

        assertEquals(Outcome.Failure(StackError.SignedOut), answer)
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

    private fun sendAndMeanwhile(
        request: ApiRequest,
        act: suspend () -> Unit,
    ): Outcome<ApiResponse> =
        runBlocking {
            app.signIn()
            val gate = Gate("/grafana$PATH")
            stack.override = gate::hold
            val call = async { app.http.send(stack.profile, request) }
            gate.awaitRequest()
            act()
            gate.open()
            call.await()
        }
}
