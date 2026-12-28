package org.dr460nf1r3.dragoneye.core.model

import java.time.Duration
import java.time.Instant

/** A value that is not current needs a mark, because it does not show the state of the stack now. */
public fun Reading<*>.isCurrentAt(now: Instant): Boolean =
    problem == null && last?.run { readAt.isFreshAt(now) } == true

/** The reading after the [answer] that came [now]. Without a [value] it is confidential. */
public fun <A, T> Reading<T>?.next(
    answer: Outcome<A>,
    now: Instant,
    value: (A) -> T?,
): Reading<T> =
    when (answer) {
        is Outcome.Failure -> {
            Reading(last = lastAfter(answer.error), problem = answer.error.toProblem())
        }

        is Outcome.Success -> {
            val read = value(answer.value)
            Reading(last = read?.let { Dated(it, now) }, problem = ReadProblem.CONFIDENTIAL.takeIf { read == null })
        }
    }

// Without a session nobody knows whose value it is. A login page in between leaves the session as it is. If the
// app cannot calculate the panel, the value from before can be wrong.
private fun <T> Reading<T>?.lastAfter(error: StackError): Dated<T>? {
    val isLost = error == StackError.SignedOut || error.toProblem() == ReadProblem.UNSUPPORTED
    return if (isLost) null else this?.last
}

/** An open alert list reads often. The same value again is only worth a write when the shown time is older. */
public fun <T> Reading<T>.isRepetitionOf(
    old: Reading<T>?,
    within: Duration,
): Boolean {
    val shown = old?.last
    val new = last
    if (shown == null || new == null) return this == old
    return problem == old.problem &&
        new.value == shown.value &&
        Duration.between(shown.readAt, new.readAt) in Duration.ZERO..within
}
