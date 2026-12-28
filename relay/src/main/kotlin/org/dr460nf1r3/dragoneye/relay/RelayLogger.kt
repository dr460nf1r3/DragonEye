package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.model.Logger

/** Writes to the log of Ktor, which goes to the standard error output. */
internal class RelayLogger(
    private val target: org.slf4j.Logger,
) : Logger {
    override fun info(message: String) {
        target.info(message)
    }

    override fun warn(
        message: String,
        cause: Throwable?,
    ) {
        target.warn(message, cause)
    }
}
