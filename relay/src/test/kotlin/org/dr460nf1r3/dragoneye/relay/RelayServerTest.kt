package org.dr460nf1r3.dragoneye.relay

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Duration

private const val WEBHOOK = "/api/v1/webhook/alertmanager"
private const val STATUS = "/api/v1/status"
private const val UNTOUCHED = """{"version":"1.2.3","startedAt":"2026-12-27T06:00:00Z"}"""
private const val AFTER_WEBHOOK =
    """{"version":"1.2.3","startedAt":"2026-12-27T06:00:00Z","lastWebhookAt":"2026-12-27T06:01:00Z"}"""
private const val SECRET = "Bearer 0123456789abcdef0123456789abcdef"
private const val TOKEN = "Bearer fedcba9876543210fedcba9876543210"

/**
 * `webhook.json` is the message that Alertmanager 0.35.1 sent for two alerts of one group, of which one ended. To
 * record it again, set the `url` in `dev/stack/alertmanager.yml` to a program that saves the body of a request, and
 * post the alerts as `StackAlert` does.
 */
class RelayServerTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val logger = FakeLogger()
    private val clock = SettableClock()
    private val pushed = mutableListOf<List<WebhookMessage.Alert>>()
    private var devices: Int? = null
    private val query = Json.encodeToString(LAST_DAY)

    @Test
    fun `an alert of the webhook is in the history`() =
        relay {
            assertEquals(HttpStatusCode.NoContent, send(WEBHOOK, header = SECRET, body = recorded("webhook")).status)

            val answer = send(HistoryQuery.PATH, header = TOKEN, body = query)

            assertEquals(HttpStatusCode.OK, answer.status)
            val page = Json.decodeFromString<HistoryPage>(answer.bodyAsText())
            assertEquals(listOf("Recorded", "Recorded"), page.occurrences.map { alert -> alert.labels["alertname"] })
            assertEquals(listOf(false, true), page.occurrences.map { alert -> alert.resolvedAt == null })
        }

    /** A webhook that somebody else sends must not wake a phone. */
    @Test
    fun `gives the alerts of an accepted webhook to the push`() =
        relay {
            send(WEBHOOK, header = TOKEN, body = recorded("webhook"))
            assertEquals(emptyList<List<WebhookMessage.Alert>>(), pushed)

            send(WEBHOOK, header = SECRET, body = recorded("webhook"))
            assertEquals(listOf(2), pushed.map { alerts -> alerts.size })
        }

    @Test
    fun `the webhook needs its secret`() =
        relay { store ->
            listOf(null, TOKEN, "").forEach { header ->
                val answer = send(WEBHOOK, header = header, body = recorded("webhook"))
                assertEquals(HttpStatusCode.Unauthorized, answer.status)
            }

            assertEquals(emptyList<Any>(), store.find(LAST_DAY).occurrences)
            assertEquals(List(3) { "Refused a webhook, because the secret is missing or wrong" }, logger.lines)
        }

    @Test
    fun `the history needs the token of the relay`() =
        relay {
            listOf(null, SECRET, "", TOKEN.removePrefix("Bearer "), TOKEN + "0").forEach { header ->
                val answer = send(HistoryQuery.PATH, header = header, body = query)
                assertEquals(HttpStatusCode.Unauthorized, answer.status)
                assertTrue(answer.bodyAsText(), "token of the relay" in answer.bodyAsText())
            }
            assertEquals(
                List(5) { "Refused a request of the app, because the token is missing or wrong" },
                logger.lines,
            )
        }

    @Test
    fun `names the problem of a body that it cannot read`() =
        relay {
            val wrongTime = query.replace(oldValue = "06:00", newValue = "x")
            val bodies = listOf("", "[]", """{"alerts": [{}]}""", wrongTime)

            bodies.forEach { body -> assertUnreadable(path = WEBHOOK, header = SECRET, body = body) }
            bodies.forEach { body -> assertUnreadable(path = HistoryQuery.PATH, header = TOKEN, body = body) }
        }

    /** Only the webhook needs a large body. */
    @Test
    fun `refuses a body that is too large`() =
        relay {
            val large = mapOf(WEBHOOK to (SECRET to 5 * 1024 * 1024), HistoryQuery.PATH to (TOKEN to 64 * 1024))
            large.forEach { (path, request) ->
                val (header, limit) = request
                val bodies = listOf(limit, limit + 1).map(" "::repeat)
                val answers = bodies.map { body -> send(path, header = header, body = body).status }

                assertEquals(path, listOf(HttpStatusCode.BadRequest, HttpStatusCode.PayloadTooLarge), answers)
            }
        }

    /** The body never ends, so a relay that reads it first does not answer. */
    @Test
    fun `refuses a wrong login before it reads the body`() =
        relay {
            listOf(WEBHOOK to TOKEN, HistoryQuery.PATH to SECRET).forEach { (path, header) ->
                assertRefusedUnread { endless ->
                    client.post(path) {
                        header(key = HttpHeaders.Authorization, value = header)
                        setBody(endless)
                    }
                }
            }
        }

    @Test
    fun `refuses a query with too many matchers`() =
        relay {
            val matcher = LabelMatcher(name = "alertname", value = "Disk")
            val answers =
                listOf(50, 51).map { count ->
                    val large = Json.encodeToString(LAST_DAY.copy(matchers = List(count) { matcher }))
                    send(HistoryQuery.PATH, header = TOKEN, body = large)
                }

            assertEquals(listOf(HttpStatusCode.OK, HttpStatusCode.BadRequest), answers.map { answer -> answer.status })
            assertEquals("""{"message":"The query has more than 50 matchers"}""", answers.last().bodyAsText())
        }

    @Test
    fun `the status has the version, the start and the last webhook`() =
        relay {
            assertStatus(UNTOUCHED)

            clock.time = NOW + Duration.ofMinutes(1)
            send(WEBHOOK, header = SECRET, body = recorded("webhook"))
            clock.time = NOW + Duration.ofMinutes(2)

            assertStatus(AFTER_WEBHOOK)
            assertEquals(emptyList<String>(), logger.lines)
        }

    @Test
    fun `the status counts the devices for each answer`() =
        relay {
            devices = 0
            assertEquals(0, Json.decodeFromString<RelayStatus>(status(TOKEN).bodyAsText()).devices)

            devices = 2
            assertEquals(2, Json.decodeFromString<RelayStatus>(status(TOKEN).bodyAsText()).devices)
        }

    @Test
    fun `a webhook that the relay does not store is not in the status`() =
        relay { store ->
            send(WEBHOOK, header = TOKEN, body = recorded("webhook"))
            send(WEBHOOK, header = SECRET, body = "[]")
            assertStatus(UNTOUCHED)

            store.close()
            val answer = send(WEBHOOK, header = SECRET, body = recorded("webhook"))
            assertEquals(HttpStatusCode.InternalServerError, answer.status)
            assertStatus(UNTOUCHED)
        }

    @Test
    fun `the status needs the token of the relay`() =
        relay {
            listOf(null, SECRET, TOKEN + "0").forEach { header ->
                val answer = status(header)
                assertEquals(HttpStatusCode.Unauthorized, answer.status)
                assertEquals("""{"message":"This is not the token of the relay"}""", answer.bodyAsText())
            }
            assertEquals(
                List(3) { "Refused a request of the app, because the token is missing or wrong" },
                logger.lines,
            )
        }

    @Test
    fun `everybody can ask if the relay runs`() =
        relay {
            assertEquals(HttpStatusCode.OK, client.get("/api/v1/health").status)
        }

    private suspend fun ApplicationTestBuilder.assertStatus(expected: String) {
        val answer = status(TOKEN)
        assertEquals(HttpStatusCode.OK, answer.status)
        assertEquals(ContentType.Application.Json, answer.contentType()?.withoutParameters())
        assertEquals(expected, answer.bodyAsText())
    }

    private suspend fun ApplicationTestBuilder.status(header: String?) =
        client.get(STATUS) { header?.let { header(key = HttpHeaders.Authorization, value = it) } }

    private suspend fun ApplicationTestBuilder.assertUnreadable(
        path: String,
        header: String,
        body: String,
    ) {
        val answer = send(path = path, header = header, body = body)
        assertEquals("$path $body", HttpStatusCode.BadRequest, answer.status)
        assertTrue(answer.bodyAsText(), answer.bodyAsText().startsWith("""{"message":"""))
    }

    private fun relay(test: suspend ApplicationTestBuilder.(OccurrenceStore) -> Unit) =
        testApplication {
            OccurrenceStore(folder.root.toPath().resolve("relay.db")).use { store ->
                val secrets = RelaySecrets(webhook = secretOf(SECRET), access = secretOf(TOKEN))
                val status = RelayStatus(version = "1.2.3", startedAt = NOW)
                application {
                    RelayServer(
                        store = store,
                        secrets = secrets,
                        clock = clock,
                        logger = logger,
                        status = { status.copy(devices = devices) },
                        onAlerts = pushed::plusAssign,
                    ).install(this)
                }
                test(store)
            }
        }

    private fun secretOf(header: String) = SharedSecret(header.removePrefix("Bearer "))

    private suspend fun ApplicationTestBuilder.send(
        path: String,
        header: String?,
        body: String,
    ) = client.post(path) {
        header?.let { header(key = HttpHeaders.Authorization, value = it) }
        setBody(body)
    }

    private fun recorded(name: String) =
        checkNotNull(javaClass.getResource("/$name.json")) { "There is no message $name" }.readText()
}
