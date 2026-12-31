package org.dr460nf1r3.dragoneye.core.assistant.tool

import org.dr460nf1r3.dragoneye.core.model.Outcome

/** Ends the call of a tool. The model gets the [reason] as an error result. It never leaves this module. */
internal class ToolFailure(
    reason: String,
) : Exception(reason) {
    val reason: String
        get() = message.orEmpty()
}

internal fun fail(reason: String): Nothing = throw ToolFailure(reason)

/** The value for the rest of a tool, which has nothing to do after a failure. */
internal fun <T> Outcome<T>.orFail(): T =
    when (this) {
        is Outcome.Success -> value
        is Outcome.Failure -> fail(error.forModel())
    }
