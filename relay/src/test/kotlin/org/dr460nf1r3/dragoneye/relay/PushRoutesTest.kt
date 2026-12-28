package org.dr460nf1r3.dragoneye.relay

import io.ktor.client.request.header
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.ApplicationTestBuilder
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistration
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PushRoutesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private var logger = FakeLogger()
    private val path = "${DeviceId.PATH}/${PHONE.value}"
    private val body = Json.encodeToString<PushEndpoint>(SUBSCRIPTION)

    @Test
    fun `the app registers a device and removes it`() =
        relay { devices ->
            repeat(times = 2) { assertEquals(HttpStatusCode.NoContent, send(HttpMethod.Put, path, body).status) }
            assertEquals(listOf(Device(PHONE, SHARED.id, SUBSCRIPTION)), devices.all())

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

            listOf(null, WEBHOOK_SECRET, "${ACCESS_TOKEN}0").forEach { token ->
                val requests =
                    listOf(HttpMethod.Put to path, HttpMethod.Delete to path, HttpMethod.Get to PushOffer.PATH)
                requests.forEach { (method, path) ->
                    assertEquals(
                        HttpStatusCode.Unauthorized,
                        send(method = method, path = path, body = body, token = token).status,
                    )
                }
            }

            assertEquals(1, devices.countOf(SHARED))
            assertEquals(9, logger.lines.size)
        }

    @Test
    fun `refuses a wrong token before it reads the body`() =
        relay {
            assertRefusedUnread { endless ->
                client.put(path) {
                    header(key = HttpHeaders.Authorization, value = "Bearer $WEBHOOK_SECRET")
                    setBody(endless)
                }
            }
        }

    @Test
    fun `refuses a device that it could never reach`() =
        relay { devices ->
            val cleartext = body.replace(oldValue = "https:", newValue = "http:")
            val wrongPort = body.replace(oldValue = "example.org/", newValue = "example.org:99999/")
            val google = Json.encodeToString<PushEndpoint>(PushEndpoint.Fcm("fid"))
            val answers =
                listOf("", "[]", """{"type":"new"}""", cleartext, wrongPort, google).map {
                    send(HttpMethod.Put, path, it)
                } +
                    listOf(HttpMethod.Put, HttpMethod.Delete).map { send(it, "${DeviceId.PATH}/phone", body) }

            answers.forEach { answer ->
                assertEquals(HttpStatusCode.BadRequest, answer.status)
                assertTrue(answer.bodyAsText(), answer.bodyAsText().startsWith("""{"message":"""))
            }
            assertEquals(emptyList<Device>(), devices.all())
        }

    @Test
    fun `tells the app that there are too many devices`() =
        relay { devices ->
            devices.save(PHONE, SUBSCRIPTION, NOW)
            devices.save(TABLET, SUBSCRIPTION, NOW)

            val answer = send(HttpMethod.Put, "${DeviceId.PATH}/${DeviceId.random().value}", body)

            assertEquals(HttpStatusCode.Forbidden, answer.status)
            assertEquals("""{"message":"The relay has too many devices"}""", answer.bodyAsText())
            assertEquals(1, logger.lines.size)
            assertEquals(HttpStatusCode.NoContent, send(HttpMethod.Put, path, body).status)
        }

    @Test
    fun `the app registers a device with its matchers`() =
        relay { devices ->
            val path = "${DeviceRegistration.PATH}/${PHONE.value}"
            val registration = DeviceRegistration(SUBSCRIPTION, ONLY_DB)

            val answer = send(HttpMethod.Put, path, Json.encodeToString(registration))

            assertEquals(HttpStatusCode.NoContent, answer.status)
            assertEquals(listOf(ONLY_DB), devices.receivers(EACH_LOGIN).map(Receiver::matchers))
        }

    @Test
    fun `refuses matchers that it cannot use`() =
        relay { devices ->
            val broken = listOf(LabelMatcher(name = "team", value = "(", LabelMatcher.Operation.MATCHES))
            listOf(broken, List(51) { ONLY_DB.single() }).forEach { matchers ->
                val body = Json.encodeToString(DeviceRegistration(SUBSCRIPTION, matchers))
                val answer = send(HttpMethod.Put, "${DeviceRegistration.PATH}/${PHONE.value}", body)

                assertEquals(HttpStatusCode.BadRequest, answer.status)
            }
            assertEquals(emptyList<Device>(), devices.all())
        }

    private fun relay(test: suspend ApplicationTestBuilder.(DeviceStore) -> Unit) =
        relayIn(folder.root.toPath(), limits = DeviceLimits(relay = 2)) { bench ->
            logger = bench.logger
            test(bench.devices)
        }
}
