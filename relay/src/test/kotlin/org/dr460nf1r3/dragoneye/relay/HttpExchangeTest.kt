package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.net.http.HttpTimeoutException
import java.time.Duration
import kotlin.time.measureTimedValue

/** The limit is real time here, because the headers must arrive before it ends. */
class HttpExchangeTest {
    private val client = HttpClient.newHttpClient()

    @Test(timeout = 20_000)
    fun `the limit is for the whole answer`() =
        MockWebServer().use { server ->
            server.start()
            server.enqueue(stalledAnswer())
            server.enqueue(MockResponse(body = "[]"))

            val (_, time) =
                measureTimedValue {
                    assertThrows(HttpTimeoutException::class.java) { server.ask(Duration.ofSeconds(1)) }
                }

            assertTrue("$time", time.inWholeMilliseconds in 1_000..5_000)
            assertEquals("[]", server.ask(Duration.ofSeconds(30)))
        }

    private fun MockWebServer.ask(
        limit: Duration,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): String {
        val request = HttpRequest.newBuilder(url("/").toUri()).build()
        return runBlocking {
            client
                .exchange(request = request, body = BodyHandlers.ofString(), dispatcher = dispatcher, limit = limit)
                .body()
        }
    }
}
