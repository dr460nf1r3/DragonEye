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
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val DRAGON = SessionState.SignedIn(UserIdentity("dragon", displayName = null, email = null))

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
