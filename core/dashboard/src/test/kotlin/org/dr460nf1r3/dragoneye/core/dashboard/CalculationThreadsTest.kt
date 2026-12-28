package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardRegex
import org.junit.Test

class CalculationThreadsTest {
    @Test(timeout = 10_000)
    fun `a regular expression ends with the screen that needs it`() {
        runBlocking {
            val hasStarted = CompletableDeferred<Unit>()
            val work =
                launch {
                    CalculationThreads().stoppable {
                        hasStarted.complete(Unit)
                        while (true) DashboardRegex.parse("/web/")?.finds("a".repeat(1_000))
                    }
                }
            hasStarted.await()

            work.cancelAndJoin()
        }
    }
}
