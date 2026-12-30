package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.logs.LogTail
import org.junit.Assert.assertEquals
import org.junit.Test

/** What a live tail of the fake and one of Loki must have in common. */
abstract class LogTailContract {
    protected abstract val server: LogServer
    private val run by lazy { LogRun(server) }

    /** The start is the time of the newest line that the caller has, and more lines can have this time. */
    @Test
    fun `opens, and then gives the lines since its start and the one that arrives`() =
        runTest {
            run.store("old" to 1, "last" to 2)
            val texts = mutableSetOf<String>()

            val storing = run.tail(from = 2).onEach { if (it == LogTail.Open) run.store("new" to 3) }
            val parts =
                storing.transformWhile { part ->
                    if (part is LogTail.Lines) texts += part.lines.map { it.text }
                    emit(part)
                    "new" !in texts
                }

            assertEquals(LogTail.Open, parts.toList().first())
            assertEquals(setOf("last", "new"), texts)
        }
}
