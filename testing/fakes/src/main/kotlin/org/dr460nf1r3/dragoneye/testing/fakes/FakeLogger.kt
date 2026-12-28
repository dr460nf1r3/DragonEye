package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.Logger

/** Keeps the lines, so a test can prove that no secret is in the log. */
class FakeLogger : Logger {
    val lines = mutableListOf<String>()

    override fun info(message: String) {
        lines += message
    }

    override fun warn(
        message: String,
        cause: Throwable?,
    ) {
        lines += (listOf(message) + generateSequence(cause) { it.cause }).joinToString(": ")
    }
}
