package org.dr460nf1r3.dragoneye.core.ui.feed

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.feedConditions
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.seconds

private val NOW = Instant.parse("2026-12-27T14:30:00Z")

class ProfileFeedTest {
    private val office = SAMPLE_PROFILE.copy(id = ProfileId("office"), name = "Office")
    private val profiles = FakeProfileStore(SAMPLE_PROFILE, office)
    private val network = FakeDeviceNetwork()
    private val visible = MutableStateFlow(true)
    private var reads = 0
    private var gate = CompletableDeferred(Unit)
    private var error: StackError? = null
    private val feed =
        ProfileFeed(profiles.own(), feedConditions(Clock.fixed(NOW, ZoneOffset.UTC), network)) { profile ->
            reads++
            gate.await()
            error?.let { Outcome.Failure(it) } ?: Outcome.Success("${profile.name} $reads")
        }

    @Test
    fun `a refresh that fails keeps the content and says why`() =
        runTest {
            val state = shown()
            val first = FeedState.Loaded("${SAMPLE_PROFILE.name} 1", time = DataTime(NOW))
            assertEquals(first, state.value)

            gate = CompletableDeferred()
            error = StackError.Unreachable
            feed.refresh()
            runCurrent()
            assertEquals(first.copy(isRefreshing = true), state.value)

            gate.complete(Unit)
            runCurrent()
            val old = first.copy(time = DataTime(NOW, isOutdated = true), problem = StackError.Unreachable)
            assertEquals(old, state.value)
        }

    @Test
    fun `content disappears when the session of its user ends`() =
        runTest {
            val state = shown()
            error = StackError.SignedOut
            feed.refresh()
            runCurrent()

            assertEquals(FeedState.Failed(StackError.SignedOut), state.value)
        }

    @Test
    fun `the phone finds a network and the screen loads without a tap`() =
        runTest {
            network.change(NetworkState.NONE)
            error = StackError.NoNetwork(NetworkState.NONE)
            val state = shown()

            error = null
            network.change(NetworkState.CONNECTED)
            advanceTimeBy(2.seconds)
            assertTrue(state.value is FeedState.Loaded)
        }

    @Test
    fun `another profile never shows the content of the one before`() =
        runTest {
            val state = shown()
            profiles.activate(office.id)
            runCurrent()

            assertEquals(FeedState.NoProfile, state.value)
            assertEquals(1, reads)
        }

    @Test
    fun `without a profile there is nothing to read`() =
        runTest {
            profiles.delete(office.id)
            profiles.delete(SAMPLE_PROFILE.id)

            assertEquals(FeedState.NoProfile, shown().value)
            assertEquals(0, reads)
        }

    @Test
    fun `a rotation reads nothing again, but a return to the screen does`() =
        runTest {
            assertTrue(shown().value is FeedState.Loaded)
            leaveFor(seconds = 1)
            assertEquals(1, reads)

            leaveFor(seconds = 10)
            assertEquals(2, reads)
        }

    @Test
    fun `a screen that comes back with a problem loads one time`() =
        runTest {
            error = StackError.SignedOut
            val state = shown()
            assertEquals(FeedState.Failed(StackError.SignedOut), state.value)

            visible.value = false
            advanceTimeBy(60.seconds)
            feed.retryProblem()
            visible.value = true
            runCurrent()
            assertEquals(2, reads)
        }

    @Test
    fun `only a problem is tried again when the user comes back`() =
        runTest {
            assertTrue(shown().value is FeedState.Loaded)

            feed.retryProblem()
            runCurrent()
            assertEquals(1, reads)
        }

    private fun TestScope.leaveFor(seconds: Int) {
        visible.value = false
        advanceTimeBy(seconds.seconds)
        visible.value = true
        runCurrent()
    }

    private fun TestScope.shown() =
        feed.shown(backgroundScope).also { state ->
            backgroundScope.launch { visible.collectLatest { if (it) state.collect {} } }
            runCurrent()
        }
}
