package org.dr460nf1r3.dragoneye.data.relay

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_ACCOUNT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

class HttpRelayAccountSourceTest {
    private val profile = SAMPLE_PROFILE.copy(relayUrl = "https://relay.example.org")

    @Test
    fun `reads the user of the token, also of a newer relay`() =
        runTest {
            val user = """"name":"anna","devices":1,"maxDevices":10,"scope":{"alternatives":[[]]}"""
            val http = FakeAuthenticatedHttp { Outcome.Success(ApiResponse(200, "{$user,\"new\":1}")) }

            val account = HttpRelayAccountSource(FakeRelayHttp(http)).account(profile)

            assertEquals(Outcome.Success(SAMPLE_ACCOUNT), account)
            assertEquals(ApiRequest(ApiRequest.Method.GET, "/api/v1/account"), http.requests.single())
        }

    /** The app then uses the paths of version 1, so another error must not look like it. */
    @Test
    fun `an older relay has no account`() =
        runTest {
            listOf(StackError.NotFound, StackError.Unreachable).forEach { error ->
                val http = FakeAuthenticatedHttp { Outcome.Failure(error) }

                assertEquals(Outcome.Failure(error), HttpRelayAccountSource(FakeRelayHttp(http)).account(profile))
            }
        }
}
