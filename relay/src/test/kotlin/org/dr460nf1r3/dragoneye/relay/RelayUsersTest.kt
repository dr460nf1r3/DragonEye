package org.dr460nf1r3.dragoneye.relay

import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.ApplicationTestBuilder
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.AlertScope
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccount
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistration
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Duration

/** What one user of the relay can see and do about another one. */
class RelayUsersTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val phone = "${DeviceRegistration.PATH}/${PHONE.value}"

    @Test
    fun `a user cannot remove, count or see the devices of another one`() =
        relay { bench ->
            val anna = token("anna", groups = listOf("db"))
            val ben = token("ben")
            assertEquals(HttpStatusCode.NoContent, register(anna).status)

            val refused = register(ben)
            val removed = send(HttpMethod.Delete, "${DeviceId.PATH}/${PHONE.value}", token = ben)

            assertEquals(HttpStatusCode.Conflict, refused.status)
            assertEquals("The answer is the same as for no device", HttpStatusCode.NoContent, removed.status)
            assertEquals(1, bench.devices.all().size)
            assertEquals(listOf(1, 0, 0), listOf(anna, ben, ACCESS_TOKEN).map { status(it).devices })
            assertEquals(listOf(1, 0, 0), listOf(anna, ben, ACCESS_TOKEN).map { account(it).devices })
            assertEquals(
                RelayAccount(name = "anna", devices = 1, maxDevices = 10, scope = AlertScope(listOf(ONLY_DB))),
                account(anna),
            )
            assertEquals(
                RelayAccount(
                    name = "shared",
                    devices = 0,
                    maxDevices = 100,
                    scope = AlertScope.EVERYTHING,
                    isShared = true,
                ),
                account(ACCESS_TOKEN),
            )
        }

    @Test
    fun `a new token ends the old one and removes the devices`() =
        relay { bench ->
            val old = token("anna")
            register(old)
            lateinit var new: RelayToken
            asOperator(folder.root.toPath()) { renewToken("anna") { token -> new = token } }

            assertEquals(HttpStatusCode.Unauthorized, send(HttpMethod.Get, RelayAccount.PATH, token = old).status)
            assertEquals(0, account(new.value).devices)
            assertEquals(emptyList<Device>(), bench.devices.all())
        }

    @Test
    fun `no path answers after the end of a user`() =
        relay {
            val anna = token("anna")
            asOperator(folder.root.toPath()) {
                remove("anna")
                remove("shared")
            }

            val paths =
                listOf(
                    HttpMethod.Get to RelayAccount.PATH,
                    HttpMethod.Get to RelayStatus.PATH,
                    HttpMethod.Get to PushOffer.PATH,
                    HttpMethod.Post to HistoryQuery.PATH,
                    HttpMethod.Put to phone,
                    HttpMethod.Put to "${DeviceId.PATH}/${PHONE.value}",
                    HttpMethod.Delete to "${DeviceId.PATH}/${PHONE.value}",
                )
            listOf(anna, ACCESS_TOKEN).forEach { token ->
                paths.forEach { (method, path) ->
                    assertEquals("$method $path", HttpStatusCode.Unauthorized, send(method, path, token = token).status)
                }
            }
        }

    @Test
    fun `a relay without the access token file refuses each shared token`() =
        relayIn(folder.root.toPath(), shared = null) {
            val anna = token("anna")

            val codes = listOf(ACCESS_TOKEN, "", null, anna).map { token -> codeOf(token) }

            assertEquals(listOf(401, 401, 401, 200), codes)
        }

    @Test
    fun `request 121 of one minute is too much for one user`() =
        relay { bench ->
            val (anna, ben) = listOf("anna", "ben").map { token(it) }
            repeat(times = 120) { account(anna) }

            val answer = send(HttpMethod.Get, RelayAccount.PATH, token = anna)
            assertEquals(HttpStatusCode.TooManyRequests, answer.status)
            assertEquals("61", answer.headers[HttpHeaders.RetryAfter])
            account(ben)
            repeat(times = 121) { account(ACCESS_TOKEN) }

            bench.clock.time = NOW + Duration.ofSeconds(61)
            account(anna)
        }

    /** The hash in a backup of the database must not be enough to use the relay. */
    @Test
    fun `the database has no token, and its hash is no token`() =
        relay {
            val anna = RelayToken(token("anna"))

            val files = checkNotNull(folder.root.listFiles()).map { file -> file.readBytes().decodeToString() }

            assertTrue(files.any { text -> anna.hash in text })
            files.forEach { text -> assertFalse(anna.value in text) }
            assertEquals(HttpStatusCode.Unauthorized, send(HttpMethod.Get, RelayAccount.PATH, token = anna.hash).status)
            assertNotEquals(RelayToken.random().value, RelayToken.random().value)
            assertEquals("32 bytes in base64", 43, anna.value.length)
        }

    @Test
    fun `the operator sees the last request to one minute`() =
        relay { bench ->
            val anna = token("anna")
            val times =
                listOf(0L, 50L, 70L).map { seconds ->
                    bench.clock.time = NOW + Duration.ofSeconds(seconds)
                    account(anna)
                    asOperator(folder.root.toPath()) { all() }.single { it.user.name == "anna" }.seenAt
                }

            assertEquals(listOf(NOW, NOW, NOW + Duration.ofSeconds(70)), times)
        }

    @Test
    fun `the log has no name and no token`() =
        relayIn(folder.root.toPath(), limits = DeviceLimits(user = 1)) { bench ->
            val anna = token("anna")
            listOf(PHONE, TABLET).forEach { device ->
                register(anna, device)
            }
            send(HttpMethod.Get, RelayAccount.PATH, token = "${anna}0")

            assertEquals(2, bench.logger.lines.size)
            listOf("anna", anna, RelayToken(anna).hash, PHONE.value, SUBSCRIPTION.url).forEach { secret ->
                assertFalse(secret in "${bench.logger.lines}")
            }
        }

    private suspend fun ApplicationTestBuilder.register(
        token: String,
        device: DeviceId = PHONE,
    ) = send(
        method = HttpMethod.Put,
        path = "${DeviceRegistration.PATH}/${device.value}",
        body = Json.encodeToString(DeviceRegistration(SUBSCRIPTION)),
        token = token,
    )

    private fun relay(test: suspend ApplicationTestBuilder.(RelayBench) -> Unit) =
        relayIn(folder.root.toPath(), test = test)

    private suspend fun token(
        name: String,
        groups: List<String> = emptyList(),
    ): String = asOperator(folder.root.toPath()) { newUser(name, UserLimits(groups)).value }

    private suspend fun ApplicationTestBuilder.codeOf(token: String?): Int =
        send(HttpMethod.Get, RelayAccount.PATH, token = token).status.value

    private suspend fun ApplicationTestBuilder.account(token: String): RelayAccount =
        Json.decodeFromString(okBody(RelayAccount.PATH, token))

    private suspend fun ApplicationTestBuilder.status(token: String): RelayStatus =
        Json.decodeFromString(okBody(RelayStatus.PATH, token))

    private suspend fun ApplicationTestBuilder.okBody(
        path: String,
        token: String,
    ): String {
        val answer = send(HttpMethod.Get, path, token = token)
        assertEquals(HttpStatusCode.OK, answer.status)
        return answer.bodyAsText()
    }
}
