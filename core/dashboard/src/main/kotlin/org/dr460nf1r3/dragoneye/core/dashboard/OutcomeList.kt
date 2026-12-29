package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.model.Outcome

/** All results, or the first failure. */
internal inline fun <T, R> List<T>.mapOrFail(change: (T) -> Outcome<R>): Outcome<List<R>> =
    Outcome.Success(
        map { item ->
            when (val result = change(item)) {
                is Outcome.Failure -> return result
                is Outcome.Success -> result.value
            }
        },
    )
