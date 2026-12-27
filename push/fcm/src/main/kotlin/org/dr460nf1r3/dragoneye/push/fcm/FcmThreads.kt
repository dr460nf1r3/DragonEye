package org.dr460nf1r3.dragoneye.push.fcm

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.future.future
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The threads for the files of Firebase and for the work of [FcmService]. */
internal class FcmThreads(
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    /** The SDK holds the phone awake for 20 seconds. */
    private val limit: Duration = 15.seconds,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    suspend fun <T> run(work: suspend () -> T): T = withContext(dispatcher) { work() }

    /**
     * Blocks the thread of the SDK, because Android can stop the process when a callback of the service returns. After
     * the [limit] it returns false, and the [work] goes on for as long as the process lives.
     */
    fun finish(work: suspend () -> Unit): Boolean =
        try {
            scope.future { work() }.get(limit.inWholeMilliseconds, TimeUnit.MILLISECONDS)
            true
        } catch (_: TimeoutException) {
            false
        }
}
