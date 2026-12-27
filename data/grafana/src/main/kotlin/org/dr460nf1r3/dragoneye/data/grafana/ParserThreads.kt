package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The threads that read an answer. A large dashboard or result would stop the main thread for several frames. */
public class ParserThreads(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    internal suspend fun <T> parse(read: () -> T): T = withContext(dispatcher) { read() }
}
