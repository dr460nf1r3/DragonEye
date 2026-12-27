package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.Outcome

/** Fails the test with the error if the call did not succeed. */
fun <T> Outcome<T>.expectSuccess(): T =
    when (this) {
        is Outcome.Success -> value
        is Outcome.Failure -> throw AssertionError("The call failed: $error")
    }
