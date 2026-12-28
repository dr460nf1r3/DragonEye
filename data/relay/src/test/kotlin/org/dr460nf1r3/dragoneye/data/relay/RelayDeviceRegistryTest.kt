package org.dr460nf1r3.dragoneye.data.relay

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistration
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RelayDeviceRegistryTest {
    private val profile = SAMPLE_PROFILE.copy(relayUrl = "https://relay.example.org")
    private val device = DeviceId("8d8ac610-566d-4ef0-9c22-186b2a5ed793")
    private val endpoint = PushEndpoint.Fcm("fid")
    private val registration =
        DeviceRegistration(endpoint, matchers = listOf(LabelMatcher(name = "team", value = "db")))
    private val path = "/api/v1/devices/8d8ac610-566d-4ef0-9c22-186b2a5ed793"
    private val newPath = "/api/v2/devices/8d8ac610-566d-4ef0-9c22-186b2a5ed793"
    private var answer: Outcome<ApiResponse> = Outcome.Success(ApiResponse(204, ""))
    private val http = FakeAuthenticatedHttp { answer }
    private val registry = RelayDeviceRegistry(FakeRelayHttp(http))

    @Test
    fun `registers and removes a device`() =
        runTest {
            assertEquals(Outcome.Success(Unit), registry.register(profile, device, registration))
            assertEquals(Outcome.Success(Unit), registry.remove(profile, device))

            val (put, delete) = http.requests
            assertEquals(Method.PUT to newPath, put.method to put.path)
            val body = checkNotNull(put.body) as RequestContent.Json
            assertEquals(registration, Json.decodeFromString<DeviceRegistration>(body.text))
            assertEquals(ApiRequest(Method.DELETE, path), delete)
        }

    /** Such a relay does not know the matchers, and refuses a body with them. */
    @Test
    fun `a relay from before its users gets only the endpoint`() =
        runTest {
            val old = FakeAuthenticatedHttp { if ("v2" in it.path) Outcome.Failure(StackError.NotFound) else answer }

            val result = RelayDeviceRegistry(FakeRelayHttp(old)).register(profile, device, registration)

            assertEquals(Outcome.Success(Unit), result)
            assertEquals(listOf(newPath, path), old.requests.map { it.path })
            assertEquals(RequestContent.Json(Json.encodeToString<PushEndpoint>(endpoint)), old.requests.last().body)
        }

    @Test
    fun `reads the offer of the relay`() =
        runTest {
            answer = Outcome.Success(ApiResponse(200, """{"vapidKey":"key","new":true}"""))

            assertEquals(Outcome.Success(PushOffer("key")), registry.offer(profile))
            assertEquals(ApiRequest(Method.GET, "/api/v1/push"), http.requests.single())

            answer = Outcome.Success(ApiResponse(200, "<html>"))
            assertTrue((registry.offer(profile) as? Outcome.Failure)?.error is StackError.Malformed)
        }

    @Test
    fun `gives the reason and the errors of the connection`() =
        runTest {
            answer = Outcome.Success(ApiResponse(400, """{"message":"The relay cannot send to this endpoint"}"""))
            val refused = Outcome.Failure(StackError.Server(400, "The relay cannot send to this endpoint"))
            assertEquals(refused, registry.register(profile, device, registration))

            answer = Outcome.Failure(StackError.Unreachable)
            assertEquals(answer, registry.register(profile, device, registration))
            assertEquals(answer, registry.remove(profile, device))
            assertEquals(answer, registry.offer(profile))
        }
}
