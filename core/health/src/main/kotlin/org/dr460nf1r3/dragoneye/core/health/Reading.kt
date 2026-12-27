package org.dr460nf1r3.dragoneye.core.health

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

/** One part of the stack health. A part without a value does not hide the others. */
public sealed interface Reading<out T> {
    public data class Known<T>(
        val value: T,
    ) : Reading<T>

    /** The role of the user may not read it. */
    public data class NotPermitted(
        val reason: String?,
    ) : Reading<Nothing>

    /** The profile does not have the service. */
    public data object NotConfigured : Reading<Nothing>

    /** The service is there, but it does not give this value. For metrics, Prometheus does not scrape the service. */
    public data object NotAvailable : Reading<Nothing>

    public data class Failed(
        val error: StackError,
    ) : Reading<Nothing>
}

public fun <T> Outcome<T>.toReading(): Reading<T> =
    when (this) {
        is Outcome.Success -> Reading.Known(value)
        is Outcome.Failure -> readingOf(error)
    }

private fun readingOf(error: StackError): Reading<Nothing> =
    if (error is StackError.Forbidden) Reading.NotPermitted(error.reason) else Reading.Failed(error)
