package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext

/** For work that would stop the main thread, for example a regular expression over thousands of label values. */
public class CalculationThreads(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    /** The [result] can wait for something else, for example for a file. */
    public suspend fun <T> calculate(result: suspend () -> T): T = withContext(dispatcher) { result() }

    /** Stops a regular expression in [work] with the coroutine, for example when the user leaves the dashboard. */
    public suspend fun <T> stoppable(work: () -> T): T = runInterruptible(dispatcher, work)

    internal fun <T> calculate(results: Flow<T>): Flow<T> = results.flowOn(dispatcher)
}
