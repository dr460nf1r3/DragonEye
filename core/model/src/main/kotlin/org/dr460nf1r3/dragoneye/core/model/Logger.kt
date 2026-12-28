package org.dr460nf1r3.dragoneye.core.model

/** The only way to write to the log. The rule `TokenInLog` checks each call, and finds it by the name `logger`. */
public interface Logger {
    public fun info(message: String)

    public fun warn(
        message: String,
        cause: Throwable? = null,
    )
}
