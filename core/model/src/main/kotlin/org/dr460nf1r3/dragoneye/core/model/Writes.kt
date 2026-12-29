package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * The result of a request that changes something. The server did its work, so an answer that the app cannot read is as
 * good as a lost one. A second attempt could make a second copy.
 */
public fun <T> Outcome<T>.ofWrite(): Outcome<T> =
    if (this is Outcome.Failure && error is StackError.Malformed) Outcome.Failure(StackError.AnswerLost) else this

/**
 * Runs a [write] to its end, also if the user leaves the screen, because the user already gave the order. The [write]
 * must also tell its result, or else no one learns what the server did.
 */
public suspend fun <T> finishWrite(write: suspend () -> T): T = withContext(NonCancellable) { write() }
