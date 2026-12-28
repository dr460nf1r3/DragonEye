package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

private const val LIMITED_AT_ONCE = 4
private val LIMIT = 2.seconds

/** For work that would stop the main thread, for example a regular expression over thousands of label values. */
internal class CalculationThreads(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    limitedDispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(LIMITED_AT_ONCE),
) {
    private val limited = CoroutineScope(SupervisorJob() + limitedDispatcher)

    /**
     * Null if the [result] takes too much time. Nothing can stop a regular expression that runs, so the app only stops
     * to wait for it, and it keeps its thread until it ends.
     */
    suspend fun <T : Any> limited(result: () -> T): T? {
        val work = limited.async { result() }
        return try {
            withTimeoutOrNull(LIMIT) { work.await() }
        } finally {
            work.cancel()
        }
    }

    suspend fun <T> calculate(result: suspend () -> T): T = withContext(dispatcher) { result() }

    fun <T> calculate(results: Flow<T>): Flow<T> = results.flowOn(dispatcher)
}
