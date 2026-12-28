package org.dr460nf1r3.dragoneye.testing.stack

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Duration

private val LIMIT = Duration.ofSeconds(30)
private const val PAUSE_MILLIS = 250L

/**
 * Reads again until the [condition] is true, because a service of the stack works on its own time. The [dispatcher] is
 * not the one of `runTest`, which does not wait for real.
 */
suspend fun <T : Any> eventually(
    read: suspend () -> T?,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    limit: Duration = LIMIT,
    condition: (T) -> Boolean,
): T =
    withContext(dispatcher) {
        val end = System.nanoTime() + limit.toNanos()
        var value = read()
        while (value == null || !condition(value)) {
            check(System.nanoTime() < end) { "The stack still gives this after $limit: ${value ?: "nothing"}" }
            delay(PAUSE_MILLIS)
            value = read()
        }
        value
    }
