package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayTokens
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PushSyncTest {
    @Test
    fun `registers at the start of the process`() =
        started { bench ->
            assertEquals(1, bench.relay.offers)
            assertEquals(setOf(HOME.id), bench.transport.registered.keys)
        }

    @Test
    fun `registers again after a change of a profile`() =
        started { bench ->
            bench.profiles.save(HOME.copy(relayUrl = "https://other.example.org"))
            runCurrent()

            assertEquals(2, bench.relay.offers)
        }

    @Test
    fun `registers again after a login and not after a sign-out`() =
        started { bench ->
            bench.login
                .setState(HOME.id, SessionState.SignedIn(UserIdentity("dragon", displayName = null, email = null)))
            runCurrent()
            assertEquals(2, bench.relay.offers)

            bench.sessions.signOut(HOME.id)
            runCurrent()
            assertEquals(2, bench.relay.offers)
        }

    /** The form saves the profile first, so the relay refuses the registration that follows it. */
    @Test
    fun `registers again when the token of the relay is saved`() =
        started { bench ->
            val tokens = RelayTokensWithPush(FakeRelayTokens(), bench.sync)

            assertEquals(Outcome.Success(Unit), tokens.save(HOME, "token"))
            runCurrent()

            assertEquals(2, bench.relay.offers)
        }

    @Test
    fun `a change of the settings does not wait, and many cause one registration`() =
        started { bench ->
            val answer = CompletableDeferred<Unit>()
            bench.relay.answer = answer

            repeat(5) {
                bench.sync.onChanged()
                runCurrent()
            }
            assertEquals(2, bench.relay.offers)
            answer.complete(Unit)
            runCurrent()

            assertEquals(3, bench.relay.offers)
        }

    private fun started(test: suspend TestScope.(PushBench) -> Unit) =
        runTest {
            val bench = PushBench(backgroundScope)
            bench.sync.start()
            runCurrent()
            test(bench)
        }
}
