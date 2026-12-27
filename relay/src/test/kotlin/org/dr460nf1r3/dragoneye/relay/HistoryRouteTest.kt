package org.dr460nf1r3.dragoneye.relay

import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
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

    private fun OkHttpClient.ask(
        port: Int,
        query: HistoryQuery,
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
        OccurrenceStore(folder.root.toPath().resolve("relay.db")).use { store ->
            runBlocking { store.saveSlowRows() }
            val server =
                embeddedServer(CIO, host = "127.0.0.1", port = 0) {
                    HistoryRoute(store = store, token = SharedSecret(token), logger = FakeLogger(), limit = limit)
                        .install(this)
                }.start()
            try {
                test(
                    runBlocking {
                        server.engine
                            .resolvedConnectors()
                            .single()
                            .port
                    },
                )
            } finally {
                server.stop()
            }
        }
    }
}
