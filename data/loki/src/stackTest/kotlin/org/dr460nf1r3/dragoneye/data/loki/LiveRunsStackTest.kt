package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.LogTail
import org.dr460nf1r3.dragoneye.core.logs.TailEnd
import org.dr460nf1r3.dragoneye.core.logs.run.LiveRuns
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState.Phase
import org.dr460nf1r3.dragoneye.core.logs.run.LogRuns
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

// In `dev/stack/loki.yml`.
private const val PERMITTED_TAILS = 2

/** The live tail of the log screen through Caddy and Grafana, in real time. */
class LiveRunsStackTest {
    private val clock = Clock.systemUTC()
    private val network = FakeDeviceNetwork()
    private val runs = LogRuns(LokiServer.source)
    private val live = LiveRuns(source = LokiServer.source, runs = runs, network = network, clock = clock)
    private val stream = LogStream(mapOf("live" to "${UUID.randomUUID()}"))
    private val selector = """{live="${stream.labels["live"]}"}"""

    @Test
    fun `new lines arrive, and the ones of a lost connection too`() =
        onRealTime {
            store("before")
            live.start(this, LokiServer.profile) { query() }
            live.state.first { it.phase == Phase.OPEN }

            store("first")
            awaitTexts("first", "before")

            network.change(NetworkState.NONE)
            live.state.first { it.phase == Phase.NO_NETWORK }
            store("lost")
            network.change(NetworkState.CONNECTED)
            awaitTexts("lost", "first", "before")

            store("last")
            awaitTexts("last", "lost", "first", "before")
            live.forget()
        }

    /** Each push is a message of its own, so Loki drops lines if the app is too slow for the messages. */
    @Test
    fun `hundreds of lines per second arrive without a lost one`() =
        onRealTime {
            live.start(this, LokiServer.profile) { query() }
            live.state.first { it.phase == Phase.OPEN }

            val sent = List(500) { "$it" }
            sent.forEach { store(it) }

            awaitTexts(*sent.reversed().toTypedArray())
            live.forget()
        }

    /** Loki counts a tail soon after it opens, so the first try can come too early. */
    @Test
    fun `one tail more than Loki permits says why it ends`() =
        onRealTime {
            val opened = Channel<Unit>(PERMITTED_TAILS)
            val others =
                List(PERMITTED_TAILS) {
                    launch { tail(selector).collect { if (it == LogTail.Open) opened.send(Unit) } }
                }
            repeat(PERMITTED_TAILS) { opened.receive() }

            eventually(read = { endWithinOneSecond() }) { it == TailEnd.TooManyTails }

            others.forEach { it.cancelAndJoin() }
        }

    @Test
    fun `Loki says what is wrong with a query`() =
        onRealTime {
            assertTrue("parse error" in problemOf("{job="))
            assertTrue("only log selector" in problemOf("rate($selector[1m])"))
        }

    private suspend fun endWithinOneSecond(): TailEnd? =
        withTimeoutOrNull(1.seconds) {
            (tail(selector).toList().last() as LogTail.Ended).reason
        }

    private suspend fun problemOf(expression: String): String {
        val end = tail(expression).toList().last() as LogTail.Ended
        return ((end.reason as TailEnd.Failed).error as StackError.QueryFailed).message
    }

    private fun tail(expression: String) =
        LokiServer.source.tail(
            profile = LokiServer.profile,
            source = LokiServer.uid,
            expression = expression,
            since = clock.instant(),
        )

    private suspend fun store(text: String) {
        LokiServer.store(listOf(LogLine(time = clock.instant(), text = text, stream = stream)))
    }

    private suspend fun awaitTexts(vararg texts: String) {
        val shown =
            eventually(read = {
                runs.result.value.answer
                    ?.run { lines.map { it.line.text } }
            }) { it.size >= texts.size }
        assertEquals(texts.toList(), shown)
    }

    private fun query(): LogQuery {
        val now = clock.instant()
        val lastMinute = TimeRange(start = now.minusSeconds(60), end = now)
        return LogQuery(source = LokiServer.uid, expression = selector, range = lastMinute)
    }

    // The screen has one thread for its state.
    private fun onRealTime(
        thread: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(1),
        steps: suspend CoroutineScope.() -> Unit,
    ) = runTest { withContext(thread) { coroutineScope(steps) } }
}
