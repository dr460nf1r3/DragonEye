package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.MockResponseBody
import okhttp3.Protocol
import okio.BufferedSink
import okio.source
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

private const val PIECE = """data: {"choices":[{"index":0,"delta":{"content":"It is"}}]}"""

/** The server writes one piece and then waits, so a client that needs the whole answer gets nothing. */
internal class StreamingTest {
    @get:Rule
    val models = ModelServerRule()
    private val gone = CountDownLatch(1)

    private inner class Endless : MockResponseBody {
        override val contentLength = -1L

        override fun writeTo(sink: BufferedSink) {
            sink.writeNow("$PIECE\n\n")
            try {
                while (!gone.await(20, TimeUnit.MILLISECONDS)) sink.writeNow(": wait\n\n")
            } catch (_: IOException) {
                gone.countDown()
            }
        }
    }

    private fun endless(): MockResponse =
        MockResponse
            .Builder()
            .addHeader(name = "Connection", value = "close")
            .body(Endless())
            .build()

    private fun BufferedSink.writeNow(text: String) {
        text.byteInputStream().source().use(::writeAll)
        flush()
    }

    @Test
    fun `a piece arrives while the server still writes, and the end of the collection closes the connection`() {
        models.server.enqueue(endless())

        val first =
            runBlocking {
                withTimeout(10.seconds) { models.client.answer(models.request(ApiFormat.OPENAI_CHAT)).first() }
            }

        assertEquals(ModelEvent.TextAdded("It is"), first)
        assertTrue("the server still writes", gone.await(10, TimeUnit.SECONDS))
    }

    @Test
    fun `a stop closes the connection of the older HTTP too`() {
        models.server.protocols = listOf(Protocol.HTTP_1_1)
        models.server.enqueue(endless())
        val arrived = CompletableDeferred<Unit>()

        runBlocking {
            val chat =
                launch {
                    models.client.answer(models.request(ApiFormat.OPENAI_CHAT)).collect { arrived.complete(Unit) }
                }
            withTimeout(10.seconds) { arrived.await() }
            chat.cancel()
            withTimeout(5.seconds) { chat.join() }
        }

        assertTrue("the server still writes", gone.await(10, TimeUnit.SECONDS))
    }
}
