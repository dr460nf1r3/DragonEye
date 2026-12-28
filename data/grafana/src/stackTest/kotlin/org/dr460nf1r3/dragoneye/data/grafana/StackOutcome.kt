package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.model.Outcome

internal fun <T> Outcome<T>.value(): T =
    when (this) {
        is Outcome.Success -> value
        is Outcome.Failure -> throw AssertionError("The stack gave $error")
    }
