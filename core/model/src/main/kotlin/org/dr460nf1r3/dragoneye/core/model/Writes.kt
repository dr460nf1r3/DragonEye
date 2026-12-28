package org.dr460nf1r3.dragoneye.core.model

/**
 * The result of a request that changes something. The server did its work, so an answer that the app cannot read is as
 * good as a lost one. A second attempt could make a second copy.
 */
public fun <T> Outcome<T>.ofWrite(): Outcome<T> =
    if (this is Outcome.Failure && error is StackError.Malformed) Outcome.Failure(StackError.AnswerLost) else this
