package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.serializer
import okhttp3.OkHttpClient
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePendingEnds
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTransportTrust
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import java.time.Duration

/** The login of the app on a simulated device. [restarted] is the same device after the end of the process. */
internal class TestApp(
    private val stack: SimulatedStack,
    val trust: TransportTrust = FakeTransportTrust(stack.trustManager),
    val storage: SealedStorage = FakeSealedStorage(),
    val pending: FakePendingEnds = FakePendingEnds(),
    private val client: OkHttpClient = OkHttpClient(),
    private val pingInterval: Duration = Duration.ofSeconds(30),
) {
    val clock = MovableClock().also { stack.clock = it }
    val logger = FakeLogger()
    val localNetwork = FakeLocalNetworkAccess()
    val network = FakeDeviceNetwork()
    private val lateWork = SupervisorJob()
    private val authentication = authenticate()
    val sessions = authentication.sessions
    val loginData = authentication.loginData
    val http = authentication.http
    val stream = authentication.stream
    val relayTokens = authentication.relayTokens
    val relayHttp = authentication.relayHttp

    fun sessionsWith(ending: SessionEnding) = authentication.sessions(ending)

    fun data() = profileDataOf(pending) { setOf(loginData) }

    /** The sessions as the app builds them, with a record of each sign-out. */
    fun recordedSessions() = sessionsWith { profile, removal -> data().end(profile, ProfileEnd.SIGNED_OUT, removal) }

    /** The app does not wait for this work. */
    suspend fun awaitLateWork() = lateWork.children.forEach { it.join() }

    fun restarted() = TestApp(stack = stack, trust = trust, storage = storage, pending = pending)

    suspend fun authorizationUrl(profile: Profile = stack.profile): String =
        sessions.beginLogin(profile).expectSuccess().authorizationUrl

    /** The redirect URI that the app receives when the user signs in. */
    suspend fun callback(profile: Profile = stack.profile): String = stack.approve(authorizationUrl(profile))

    suspend fun signIn(profile: Profile = stack.profile): TestApp {
        val result = sessions.completeLogin(callback(profile))
        check(result == LoginResult.SignedIn) { "The login gave $result" }
        return this
    }

    suspend fun state(): SessionState = sessions.state(stack.profile.id).first()

    suspend fun get(
        path: String = "/api/user",
        profile: Profile = stack.profile,
    ): Outcome<ApiResponse> = http.send(profile, ApiRequest(ApiRequest.Method.GET, path))

    private fun authenticate(): Authentication {
        val transport =
            Transport(
                client = client,
                trust = trust,
                localNetwork = localNetwork,
                network = network,
                pingInterval = pingInterval,
            )
        return Authentication(
            transport = transport,
            storage = storage,
            endedLogins = pending,
            clock = clock,
            logger = logger,
            scope = CoroutineScope(lateWork),
        )
    }

    /** What the encrypted file has before the encryption. */
    suspend fun savedText(): String =
        storage
            .open("sessions", JsonDataSerializer(serializer<JsonObject>(), JsonObject(emptyMap())))
            .data
            .first()
            .toString()
}
