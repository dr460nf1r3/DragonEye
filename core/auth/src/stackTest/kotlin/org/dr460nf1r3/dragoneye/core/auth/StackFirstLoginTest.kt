package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.Newcomer
import org.junit.Assert.assertEquals
import org.junit.Test

/** Grafana creates a user at the first request, and it refuses the requests that come at the same time. */
class StackFirstLoginTest {
    private val paths = listOf("/api/user", "/api/org", "/api/search", "/api/datasources", "/api/frontend/settings")

    @Test
    fun `the parallel requests after the first login of a user keep the session`() =
        runTest {
            repeat(ROUNDS) {
                Newcomer.forget()
                val device = StackDevice()
                val callback = Newcomer.browser().authorize(device.authorizationUrl())
                assertEquals(LoginResult.SignedIn, device.sessions.completeLogin(callback))
                val saved = device.readFile()

                val answers = paths.map { path -> async { device.send(ApiRequest(Method.GET, path)) } }.awaitAll()

                answers.forEach { answer -> answer.expectSuccess() }
                assertEquals("The tokens of the login are still in use", saved, device.readFile())
            }
        }

    private companion object {
        const val ROUNDS = 5
    }
}
