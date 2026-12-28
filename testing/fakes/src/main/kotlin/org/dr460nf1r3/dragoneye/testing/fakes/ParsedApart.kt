package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import kotlin.coroutines.CoroutineContext

/**
 * Fails if the calling thread reads an answer that the [call] gets, and not the parser threads. The [body] gives the
 * answer for a path. The [call] must read each of them, so an answer must have the form that it expects.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun assertParsedApart(
    body: (String) -> String = { "{}" },
    call: suspend (FakeAuthenticatedHttp, ParserThreads) -> Unit,
) {
    runTest {
        val held = HeldDispatcher()
        val http = FakeAuthenticatedHttp { Outcome.Success(ApiResponse(status = 200, body = body(it.path))) }
        val caller = launch { call(http, ParserThreads(held)) }
        runCurrent()
        assertTrue("The call sent no request", http.requests.isNotEmpty())
        assertFalse("The calling thread read the answer", caller.isCompleted)

        while (held.hasWork) {
            held.work()
            runCurrent()
        }
        assertTrue("The calling thread read some of the answers", held.done >= http.requests.size)
        caller.join()
    }
}

private class HeldDispatcher : CoroutineDispatcher() {
    private val waiting = ArrayDeque<Runnable>()
    var done = 0
        private set
    val hasWork get() = waiting.isNotEmpty()

    override fun dispatch(
        context: CoroutineContext,
        block: Runnable,
    ) {
        waiting += block
    }

    fun work() {
        waiting.removeFirst().run()
        done++
    }
}
