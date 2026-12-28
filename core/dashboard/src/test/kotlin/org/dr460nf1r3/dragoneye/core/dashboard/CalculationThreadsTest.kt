package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.util.concurrent.CountDownLatch

class CalculationThreadsTest {
    @Test(timeout = 10_000)
    fun `a calculation ends with the screen that needs it`() {
        runBlocking {
            val hasStarted = CompletableDeferred<Unit>()
            val work =
                launch {
                    CalculationThreads().stoppable {
                        hasStarted.complete(Unit)
                        CountDownLatch(1).await()
                    }
                }
            hasStarted.await()

            work.cancelAndJoin()
        }
    }
}
