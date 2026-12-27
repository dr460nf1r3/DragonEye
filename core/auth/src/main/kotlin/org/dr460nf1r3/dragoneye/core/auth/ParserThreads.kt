package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The threads on which a data module reads an answer. A view model calls from the main thread, and a large answer would
 * stop it for several frames.
 */
public class ParserThreads(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    public suspend fun <T> parse(read: () -> T): T = withContext(dispatcher) { read() }
}
