package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceRegistry
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushTransport
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayAccountSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

/** The phone must not register with a token of the relay that is about to go. */
@OptIn(ExperimentalCoroutinesApi::class)
class PushPauseTest {
    private val home = SAMPLE_PROFILE.copy(relayUrl = "https://relay.example.org")
    private val store = FakeNotificationStore()
    private val registrar =
        PushRegistrar(
            profiles = FakeProfileStore(home),
            store = store,
            registry = FakeDeviceRegistry(PushOffer("key")),
            accounts = FakeRelayAccountSource(),
            transports = setOf(FakePushTransport(PushWay.UNIFIED_PUSH)),
        )

    private suspend fun isRegistered() = store.state(home.id).first().device != null

    private fun TestScope.pause() =
        CompletableDeferred<Unit>().also { end ->
            launch { registrar.pauseDuring { end.await() } }
            runCurrent()
        }

    @Test
    fun `a registration waits for the end of each pause`() =
        runTest {
            val first = pause()
            val second = pause()
            val sync = launch { registrar.sync() }
            runCurrent()

            first.complete(Unit)
            runCurrent()
            assertEquals(false, isRegistered())

            second.complete(Unit)
            sync.join()
            assertEquals(true, isRegistered())
        }

    @Test
    fun `the phone can leave a relay in a pause, and a failure ends it`() =
        runTest {
            registrar.sync()

            supervisorScope {
                val work =
                    async {
                        registrar.pauseDuring {
                            registrar.leave(home)
                            error("The work failed")
                        }
                    }
                work.join()
            }

            assertEquals(false, isRegistered())
            registrar.sync()
            assertEquals(true, isRegistered())
        }
}
