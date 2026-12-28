package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Fails with the error of the test, or gives the [value] if there is none. */
internal inline fun <T> StackError?.orElse(value: () -> T): Outcome<T> =
    this?.let { Outcome.Failure(it) } ?: Outcome.Success(value())
