package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The new token can belong to another user of the relay. */
@OptIn(ExperimentalCoroutinesApi::class)
class RelayTokensWithPushTest {
    @Test
    fun `a new token leaves the relay with the old one`() =
        runTest {
            val bench = registered(this)
            val device = bench.device()
            bench.relay.answer = CompletableDeferred()

            val save = launch { bench.tokens.save(HOME, "new") }
            runCurrent()
            assertEquals("The relay needs the old token", "old", bench.savedTokens.tokenOf(HOME.id))
            bench.relay.answer?.complete(Unit)
            save.join()
            runCurrent()

            assertEquals(listOf(device), bench.relay.removed)
            assertEquals("new", bench.savedTokens.tokenOf(HOME.id))
            assertNotNull("The phone registers again", bench.device())
            assertNotEquals(device, bench.device())
        }

    @Test
    fun `a relay that is down does not stop the new token`() =
        runTest {
            val bench = registered(this)
            bench.relay.answer = CompletableDeferred()

            bench.tokens.save(HOME, "new")

            assertEquals("new", bench.savedTokens.tokenOf(HOME.id))
            assertTrue("$currentTime ms", currentTime in 1..5_000)
        }

    @Test
    fun `a token that cannot be saved leaves the phone registered`() =
        runTest {
            val bench = registered(this)
            bench.savedTokens.error = StackError.StorageFailed

            bench.tokens.save(HOME, "new")
            runCurrent()

            assertNotNull(bench.device())
        }

    private suspend fun registered(scope: TestScope): PushBench {
        val bench = PushBench(scope.backgroundScope)
        bench.savedTokens.save(HOME, "old")
        bench.sync.start()
        scope.runCurrent()
        assertNotNull(bench.device())
        return bench
    }
}
