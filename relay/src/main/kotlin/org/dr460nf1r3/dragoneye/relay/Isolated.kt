package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** The text of an error can have an address or a token, so the log only gets the name. */
internal val Throwable.name: String
    get() = javaClass.simpleName

/**
 * The border around work that must not end other work, whatever it throws. This is the only place of the relay that
 * catches each error. A cancellation of the caller goes on, but one that only the [work] knows is a failure.
 */
internal suspend fun <T> isolated(work: suspend () -> T): Result<T> =
    try {
        Result.success(work())
    } catch (expected: Throwable) {
        currentCoroutineContext().ensureActive()
        Result.failure(expected)
    }
