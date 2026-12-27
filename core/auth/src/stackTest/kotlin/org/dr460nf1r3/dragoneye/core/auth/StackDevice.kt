package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTransportTrust
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.ScriptedBrowser
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import java.time.Clock
import java.time.Duration

/** The login of the app against the test stack. Only the files, the permission and the log are not real. */
internal class StackDevice(
    private val storage: SealedStorage = FakeSealedStorage(),
    private val clock: Clock = Clock.systemUTC(),
    val profile: Profile = TestStack.profile,
) {
    private val transport =
        Transport(TestStack.client(), FakeTransportTrust(TestStack.trustManager), FakeLocalNetworkAccess())
    private val authentication =
        Authentication(transport = transport, storage = storage, clock = clock, logger = FakeLogger())
    private val file = storage.open("sessions", JsonDataSerializer(serializer<JsonObject>(), JsonObject(emptyMap())))
    val sessions = authentication.sessions
    val relayTokens = authentication.relayTokens
    val relayHttp = authentication.relayHttp

    /** The same device at a time when the access token is expired. */
    fun later(by: Duration = Duration.ofHours(2)): StackDevice = StackDevice(storage, Clock.offset(clock, by), profile)

    suspend fun authorizationUrl(): String = sessions.beginLogin(profile).expectSuccess().authorizationUrl

    suspend fun signIn(user: StackUser): LoginResult =
        sessions.completeLogin(ScriptedBrowser(user).authorize(authorizationUrl()))

    suspend fun state(): SessionState = sessions.state(profile.id).first()

    suspend fun readUser(): Outcome<ApiResponse> = send(ApiRequest(ApiRequest.Method.GET, "/api/user"))

    suspend fun send(request: ApiRequest): Outcome<ApiResponse> = authentication.http.send(profile, request)

    suspend fun readFile(): JsonObject = file.data.first()

    suspend fun changeFile(change: (JsonObject) -> JsonObject) {
        file.updateData { change(it) }
    }
}
