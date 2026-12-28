package org.dr460nf1r3.dragoneye.relay

import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.concurrent.thread
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue
import kotlin.time.toJavaDuration

/** `RelayServerTest` has the usual answers. Only a real server sees that a client closes its connection. */
class HistoryRouteTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val token = "0123456789abcdef".repeat(2)
    private val client = OkHttpClient()

    @Test
    fun `a query ends when the app closes the connection`() =
        server(limit = 1.minutes) { port ->
            val hasty = client.newBuilder().callTimeout(1.seconds.toJavaDuration()).build()
            assertThrows(IOException::class.java) { hasty.ask(port, SLOW).execute() }

            val (code, time) =
                measureTimedValue {
                    client.ask(port, LAST_DAY.copy(limit = 1)).execute().use { it.code }
                }

            assertEquals(200, code)
            assertTrue("$time", time < 3.seconds)
        }

    @Test
    fun `a query that takes too long ends with a reason`() =
        server(limit = 1.seconds) { port ->
            client.ask(port, SLOW).execute().use { answer ->
                assertEquals(503, answer.code)
                assertEquals(
                    """{"message":"The query takes too long. Use a shorter time range."}""",
                    answer.body.string(),
                )
            }
        }

    /** The fingerprint is not secret for a user who sees the alert at another place. */
    @Test
    fun `a query for the fingerprint of a foreign alert is empty`() =
        server(limit = 1.minutes) { port ->
            val anna = userOf(group = "db")
            val pages =
                listOf("db", "web").map { team ->
                    val query = LAST_DAY.copy(fingerprint = Fingerprint(alertOf(team).fingerprint))
                    client.ask(port, query, anna).execute().use { it.body.string() }
                }

            assertEquals(listOf(1, 0), pages.map { Json.decodeFromString<HistoryPage>(it).occurrences.size })
        }

    @Test
    fun `a matcher of the query does not widen the history of a user`() =
        server(limit = 1.minutes) { port ->
            val anna = userOf(group = "db")
            val everything = listOf(LabelMatcher(name = "team", value = ".*", LabelMatcher.Operation.MATCHES))
            val notDb = listOf(LabelMatcher(name = "team", value = "db", LabelMatcher.Operation.NOT_EQUALS))

            val names =
                listOf(emptyList(), everything, notDb).map { matchers ->
                    client.ask(port, LAST_DAY.copy(matchers = matchers), anna).execute().use { answer ->
                        val page = Json.decodeFromString<HistoryPage>(answer.body.string())
                        page.occurrences.map { it.labels["team"] }
                    }
                }

            assertEquals(listOf(listOf("db"), listOf("db"), emptyList()), names)
        }

    /** An empty history would say that there was no alert. */
    @Test
    fun `refuses a matcher that cannot match anything`() =
        server(limit = 1.minutes) { port ->
            val team = LabelMatcher(name = "team", value = "db")
            val refused =
                listOf(
                    team.copy(value = "(", operation = LabelMatcher.Operation.MATCHES),
                    team.copy(value = "(", operation = LabelMatcher.Operation.NOT_MATCHES),
                    team.copy(name = ""),
                    team.copy(value = "a".repeat(1_001)),
                    team.copy(name = "a".repeat(1_001)),
                )
            val answers =
                (refused.map { listOf(team, it) } + listOf(listOf(team.copy(value = "a".repeat(1_000))))).map { query ->
                    client.ask(port, LAST_DAY.copy(matchers = query)).execute().use { it.code to it.body.string() }
                }

            val reason = """{"message":"A matcher of the query is not valid or too long"}"""
            assertEquals(List(refused.size) { 400 to reason }, answers.dropLast(1))
            assertEquals(200, answers.last().first)
        }

    /** One slow query of a user holds the only connection for the queries, so more of them would stop the others. */
    @Test
    fun `a user has two queries at the same time and the shared token has more`() =
        server(limit = 1.seconds) { port ->
            val anna = userOf(group = null)

            assertEquals(listOf(429, 503, 503), codesOfThree(port, anna))
            assertEquals(listOf(503, 503, 503), codesOfThree(port, token))
            assertEquals("Each turn ends with its query", 503, client.ask(port, SLOW, anna).execute().use { it.code })
        }

    private fun codesOfThree(
        port: Int,
        token: String,
    ): List<Int> {
        val codes = ConcurrentLinkedQueue<Int>()
        List(3) { thread { client.ask(port, SLOW, token).execute().use { codes += it.code } } }.forEach(Thread::join)
        return codes.sorted()
    }

    private fun userOf(group: String?): String =
        runBlocking {
            asOperator(folder.root.toPath()) { newUser("anna", UserLimits(groups = listOfNotNull(group))) }.value
        }

    private fun alertOf(team: String) = firing(team, minutesAgo = 1).run { copy(labels = labels + ("team" to team)) }

    private fun OkHttpClient.ask(
        port: Int,
        query: HistoryQuery,
        token: String = this@HistoryRouteTest.token,
    ): Call =
        newCall(
            Request
                .Builder()
                .url("http://127.0.0.1:$port${HistoryQuery.PATH}")
                .header(name = "Authorization", value = "Bearer $token")
                .post(Json.encodeToString(query).toRequestBody())
                .build(),
        )

    private fun server(
        limit: Duration,
        test: (Int) -> Unit,
    ) {
        val file = folder.root.toPath().resolve("relay.db")
        OccurrenceStore(file).use { store ->
            runBlocking {
                store.saveSlowRows()
                store.save(listOf("db", "web").map(::alertOf), NOW)
            }
            UserStore(file).use { users ->
                serve(HistoryRoute(store = store, login = loginOf(users, token), scopes = GROUPS, limit = limit), test)
            }
        }
    }

    private fun serve(
        route: HistoryRoute,
        test: (Int) -> Unit,
    ) {
        val server = embeddedServer(CIO, host = "127.0.0.1", port = 0) { route.install(this) }.start()
        try {
            val connectors = runBlocking { server.engine.resolvedConnectors() }
            test(connectors.single().port)
        } finally {
            server.stop()
        }
    }
}
