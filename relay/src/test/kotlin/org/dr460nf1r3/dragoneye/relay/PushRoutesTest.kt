package org.dr460nf1r3.dragoneye.relay

import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val SECRET = "0123456789abcdef0123456789abcdef"
private const val TOKEN = "fedcba9876543210fedcba9876543210"

class PushRoutesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val logger = FakeLogger()
    private val path = "${DeviceId.PATH}/${PHONE.value}"
    private val body = Json.encodeToString<PushEndpoint>(SUBSCRIPTION)

    @Test
    fun `the app registers a device and removes it`() =
        relay { devices ->
            repeat(times = 2) { assertEquals(HttpStatusCode.NoContent, send(HttpMethod.Put, path, body).status) }
            assertEquals(listOf(Device(PHONE, SUBSCRIPTION)), devices.all())

            repeat(times = 2) { assertEquals(HttpStatusCode.NoContent, send(HttpMethod.Delete, path).status) }
            assertEquals(emptyList<Device>(), devices.all())
        }

    @Test
    fun `offers its key and no FCM`() =
        relay {
            val answer = send(HttpMethod.Get, PushOffer.PATH)

            assertEquals(HttpStatusCode.OK, answer.status)
            assertEquals(PushOffer("public"), Json.decodeFromString<PushOffer>(answer.bodyAsText()))
        }

    @Test
    fun `each request needs the token of the relay`() =
        relay { devices ->
            devices.save(PHONE, SUBSCRIPTION, NOW)

            listOf(null, SECRET, TOKEN + "0").forEach { token ->
                val requests =
                    listOf(HttpMethod.Put to path, HttpMethod.Delete to path, HttpMethod.Get to PushOffer.PATH)
                requests.forEach { (method, path) ->
                    assertEquals(
                        HttpStatusCode.Unauthorized,
                        send(method = method, path = path, body = body, token = token).status,
                    )
                }
            }

            assertEquals(1, devices.count())
            assertEquals(9, logger.lines.size)
        }

    @Test
    fun `refuses a device that it could never reach`() =
        relay { devices ->
            val cleartext = body.replace(oldValue = "https:", newValue = "http:")
            val google = Json.encodeToString<PushEndpoint>(PushEndpoint.Fcm("fid"))
            val answers =
                listOf("", "[]", """{"type":"new"}""", cleartext, google).map { send(HttpMethod.Put, path, it) } +
                    listOf(HttpMethod.Put, HttpMethod.Delete).map { send(it, "${DeviceId.PATH}/phone", body) }

            answers.forEach { answer ->
                assertEquals(HttpStatusCode.BadRequest, answer.status)
                assertTrue(answer.bodyAsText(), answer.bodyAsText().startsWith("""{"message":"""))
            }
            assertEquals(emptyList<Device>(), devices.all())
        }

    private fun relay(test: suspend ApplicationTestBuilder.(DeviceStore) -> Unit) =
        testApplication {
            DeviceStore(folder.root.toPath().resolve("relay.db")).use { devices ->
                val secrets = RelaySecrets(webhook = SharedSecret(SECRET), access = SharedSecret(TOKEN))
                application {
                    PushRoutes(
                        devices = devices,
                        offer = PushOffer("public"),
                        ways = setOf(FakePushSender().way),
                        secrets = secrets,
                        clock = CLOCK,
                        logger = logger,
                    ).install(this)
                }
                test(devices)
            }
        }

    private suspend fun ApplicationTestBuilder.send(
        method: HttpMethod,
        path: String,
        body: String = "",
        token: String? = TOKEN,
    ) = client.request(path) {
        this.method = method
        token?.let { header(key = HttpHeaders.Authorization, value = "Bearer $it") }
        setBody(body)
    }
}
