package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.wear.ActionLog
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

abstract class ActionLogContract {
    protected abstract val log: ActionLog

    @Test
    fun `an action is new one time until its message is too old`() =
        runTest {
            assertEquals(listOf(true, false, true), listOf("1", "1", "2").map { log.add(it, until = END, now = START) })

            assertEquals("the last moment", false, log.add("1", until = END, now = END))
            assertEquals(true, log.add("1", until = END, now = END.plusMillis(1)))
        }

    private companion object {
        val START: Instant = Instant.parse("2026-12-27T14:00:00Z")
        val END: Instant = START.plusSeconds(60)
    }
}
