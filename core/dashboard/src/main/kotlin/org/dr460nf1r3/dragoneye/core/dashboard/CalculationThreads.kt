package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/** For work that would stop the main thread, for example a regular expression over thousands of label values. */
internal class CalculationThreads(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    suspend fun <T> calculate(result: suspend () -> T): T = withContext(dispatcher) { result() }

    fun <T> calculate(results: Flow<T>): Flow<T> = results.flowOn(dispatcher)
}
