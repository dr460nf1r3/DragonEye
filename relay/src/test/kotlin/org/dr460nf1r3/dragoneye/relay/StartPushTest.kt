package org.dr460nf1r3.dragoneye.relay

import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StartPushTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val token = "0123456789abcdef".repeat(2)

    @Test
    fun `offers FCM and accepts its devices only with a Firebase project`() {
        val project = FcmProject(serviceAccount("https://oauth2.googleapis.com/token"), FCM_APP)

        assertEquals(FCM_APP to HttpStatusCode.NoContent, offerAndRegistration(project))
        assertEquals(null to HttpStatusCode.BadRequest, offerAndRegistration(project = null))
    }

    private fun offerAndRegistration(project: FcmProject?): Pair<Any?, HttpStatusCode> {
        var result: Pair<Any?, HttpStatusCode>? = null
        val file = folder.root.toPath().resolve("relay.db")
        testApplication {
            UserStore(file).use { users ->
                DeviceStore(file).use { devices ->
                    val login = loginOf(users, shared = token)
                    application { startPush(devices = devices, login = login, fcm = project, logger = FakeLogger()) }
                    result = askForPush()
                }
            }
        }
        return checkNotNull(result)
    }

    private suspend fun ApplicationTestBuilder.askForPush(): Pair<Any?, HttpStatusCode> {
        val offer = client.get(PushOffer.PATH) { bearerAuth(token) }.bodyAsText()
        val answer =
            client.put("${DeviceId.PATH}/${PHONE.value}") {
                bearerAuth(token)
                setBody(Json.encodeToString<PushEndpoint>(PushEndpoint.Fcm("fid")))
            }
        return Json.decodeFromString<PushOffer>(offer).fcm to answer.status
    }
}
