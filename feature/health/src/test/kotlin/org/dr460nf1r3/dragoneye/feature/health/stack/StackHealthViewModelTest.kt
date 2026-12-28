package org.dr460nf1r3.dragoneye.feature.health.stack

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.health.StackHealth
import org.dr460nf1r3.dragoneye.core.health.StackHealthSource
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.health.HEALTHY
import org.dr460nf1r3.dragoneye.feature.health.NOW
import org.dr460nf1r3.dragoneye.feature.health.PROBLEMS
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeStackHealthSource
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class StackHealthViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val office = SAMPLE_PROFILE.copy(id = ProfileId("office"), name = "Office")
    private val profiles = FakeProfileStore(SAMPLE_PROFILE, office)
    private val fake = FakeStackHealthSource(HEALTHY)
    private var gate = CompletableDeferred(Unit)
    private val source =
        object : StackHealthSource {
            override suspend fun read(profile: Profile): StackHealth {
                gate.await()
                return fake.read(profile)
            }
        }
    private val visible = MutableStateFlow(true)

    @Test
    fun `reads the stack of the active profile`() =
        runTest {
            gate = CompletableDeferred()
            val viewModel = shown()
            assertEquals(FeedState.Loading, viewModel.state.value)

            gate.complete(Unit)
            runCurrent()
            assertEquals(loaded(SAMPLE_PROFILE, HEALTHY), viewModel.state.value)
        }

    @Test
    fun `without a profile there is nothing to read`() =
        runTest {
            val viewModel = shown(FakeProfileStore())

            assertEquals(FeedState.NoProfile, viewModel.state.value)
            assertEquals(0, fake.reads)
        }

    @Test
    fun `a refresh keeps the old values until the new ones are there`() =
        runTest {
            val viewModel = shown()
            val before = loaded(SAMPLE_PROFILE, HEALTHY)
            gate = CompletableDeferred()
            fake.health = PROBLEMS
            viewModel.refresh()
            runCurrent()
            assertEquals(before.copy(isRefreshing = true), viewModel.state.value)

            gate.complete(Unit)
            runCurrent()
            assertEquals(loaded(SAMPLE_PROFILE, PROBLEMS), viewModel.state.value)
        }

    @Test
    fun `another profile never shows the values of the one before`() =
        runTest {
            val viewModel = shown()
            gate = CompletableDeferred()
            profiles.activate(office.id)
            runCurrent()
            assertEquals(FeedState.Loading, viewModel.state.value)

            gate.complete(Unit)
            runCurrent()
            assertEquals(loaded(office, HEALTHY), viewModel.state.value)
        }

    @Test
    fun `a rotation reads nothing again, but a return to the screen does`() =
        runTest {
            shown()
            leaveFor(1.seconds)
            assertEquals(1, fake.reads)

            leaveFor(10.seconds)
            assertEquals(2, fake.reads)
        }

    private fun loaded(
        profile: Profile,
        health: StackHealth,
    ) = FeedState.Loaded(ProfileHealth(profile.name, health), DataTime(NOW))

    private fun TestScope.leaveFor(time: Duration) {
        visible.value = false
        advanceTimeBy(time)
        visible.value = true
        runCurrent()
    }

    private fun TestScope.shown(store: FakeProfileStore = profiles): StackHealthViewModel {
        val viewModel =
            StackHealthViewModel(
                profiles = store,
                source = source,
                network = FakeDeviceNetwork(),
                clock = Clock.fixed(NOW, ZoneOffset.UTC),
            )
        backgroundScope.launch { visible.collectLatest { if (it) viewModel.state.collect {} } }
        runCurrent()
        return viewModel
    }
}
