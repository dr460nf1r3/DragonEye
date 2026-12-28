package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Test
import java.sql.SQLException
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class RelayTasksTest {
    private val logger = FakeLogger()
    private val tasks = RelayTasks(logger)

    /** A task that ends lets the history grow until somebody restarts the relay. */
    @Test
    fun `a task goes on after each error and says that it fails`() =
        runTest {
            val failures = listOf(null, SQLException("disk is full"), OutOfMemoryError("secret"), null).iterator()
            val states = mutableListOf<List<String>>()
            backgroundScope.launch {
                tasks.repeat(name = "cleanup", pause = 1.hours) { failures.next()?.let { throw it } }
            }

            repeat(times = 4) {
                testScheduler.runCurrent()
                states += tasks.failing
                testScheduler.advanceTimeBy(1.hours)
            }

            assertEquals(listOf(emptyList(), listOf("cleanup"), listOf("cleanup"), emptyList()), states)
            assertEquals(
                listOf("The task cleanup fails: disk is full", "The task cleanup works again"),
                logger.lines,
            )
        }

    @Test
    fun `the log has no text of an unknown error`() =
        runTest {
            backgroundScope.launch {
                tasks.repeat(name = "cleanup", pause = 1.hours) { error("https://push.example.org/up1") }
            }
            testScheduler.advanceTimeBy(1.minutes)

            assertEquals(listOf("The task cleanup fails: IllegalStateException"), logger.lines)
        }
}
