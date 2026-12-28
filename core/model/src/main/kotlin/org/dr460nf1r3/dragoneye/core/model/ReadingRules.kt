package org.dr460nf1r3.dragoneye.core.model

import java.time.Duration
import java.time.Instant

/** A value that is not current needs a mark, because it does not show the state of the stack now. */
public fun Reading<*>.isCurrentAt(now: Instant): Boolean =
    problem == null && last?.run { readAt.isFreshAt(now) } == true

/** The reading after the [answer] that came [now]. */
public fun <A, T> Reading<T>?.next(
    answer: Outcome<A>,
    now: Instant,
    value: (A) -> T,
): Reading<T> =
    when (answer) {
        is Outcome.Failure -> Reading(last = this?.last, problem = answer.error.toProblem())
        is Outcome.Success -> Reading(last = Dated(value(answer.value), now), problem = null)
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
