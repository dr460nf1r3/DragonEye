package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionsWithPushTest {
    @Test
    fun `a sign-out removes the phone from the relay first`() =
        runTest {
            val bench = registered(this)
            val device = bench.device()
            bench.relay.answer = CompletableDeferred()
            val signOut = bench.signOut(this)

            assertEquals("the relay needs its token", DRAGON, bench.state())
            bench.relay.answer?.complete(Unit)
            signOut.join()

            assertEquals(listOf(device), bench.relay.removed)
            assertNull(bench.device())
            assertEquals(SessionState.SignedOut, bench.state())
        }

    @Test
    fun `a relay that is down does not stop the sign-out`() =
        runTest {
            val bench = registered(this)
            bench.relay.answer = CompletableDeferred()

            bench.signOut(this).join()

            assertEquals(SessionState.SignedOut, bench.state())
            assertTrue("$currentTime ms", currentTime in 1..5_000)

            bench.relay.answer?.complete(Unit)
            runCurrent()
            assertEquals("the push service stays registered", emptySet<ProfileId>(), bench.transport.registered.keys)
        }

    /** The new profile can start a registration, which would leave a device at the relay after the end of its token. */
    @Test
    fun `a change with a sign-out registers nothing before the old login is gone`() =
        runTest {
            val bench = registered(this)
            val device = bench.device()
            bench.sync.start()
            runCurrent()

            bench.sessions.signOutWith(HOME.id) {
                assertEquals("the relay needs its token", listOf(device), bench.relay.removed)
                bench.profiles.save(HOME.copy(name = "House")).also { runCurrent() }
                assertNull(bench.device())
                Outcome.Success(Unit)
            }

            assertEquals(SessionState.SignedOut, bench.state())
        }

    @Test
    fun `a change that fails keeps the login and registers the phone again`() =
        runTest {
            val bench = registered(this)
            val failure = Outcome.Failure(StackError.StorageFailed)
            bench.sync.start()
            runCurrent()

            val result = bench.sessions.signOutWith<Unit>(HOME.id) { failure }
            runCurrent()

            assertEquals(failure to DRAGON, result to bench.state())
            assertNotNull(bench.device())
        }

    private suspend fun registered(scope: TestScope): PushBench {
        val bench = PushBench(scope.backgroundScope)
        bench.login.setState(HOME.id, DRAGON)
        bench.registrar.sync()
        assertNotNull(bench.device())
        return bench
    }

    private fun PushBench.signOut(scope: TestScope) =
        scope.launch { sessions.signOut(HOME.id) }.also { scope.runCurrent() }

    private suspend fun PushBench.state() = login.state(HOME.id).first()
}
