package org.dr460nf1r3.dragoneye.feature.query.target

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget.Health
import org.dr460nf1r3.dragoneye.core.query.target.TargetFilter
import org.dr460nf1r3.dragoneye.core.query.target.TargetSource
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.feature.query.listing.LISTED_AT
import org.dr460nf1r3.dragoneye.feature.query.navigation.TargetsKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTargetSource
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.MovedClock
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.feedConditions
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

private val WORK = SAMPLE_PROFILE.copy(id = ProfileId("work"))

class TargetsViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val clock = MovedClock()
    private val profiles = FakeProfileStore(SAMPLE_PROFILE, WORK)
    private val source =
        FakeTargetSource().apply {
            targets += target(pool = "node", host = "web-1:9100")
            targets += target(pool = "node", host = "web-2:9100", error = "connection refused")
            targets += target(pool = "grafana", host = "grafana:3000")
        }

    @Test
    fun `the key gives the first filter, and the user can remove it`() =
        runTest {
            val viewModel = open(TargetsKey(health = Health.DOWN)).also { watch(it) }
            assertEquals(listOf("web-2:9100"), viewModel.hosts())

            viewModel.toggle(Health.DOWN)
            runCurrent()
            assertEquals(listOf("web-2:9100", "web-1:9100", "grafana:3000"), viewModel.hosts())
        }

    @Test
    fun `the key gives the first search`() =
        runTest {
            val viewModel = open(TargetsKey(search = "web-2")).also { watch(it) }

            assertEquals(listOf("web-2:9100"), viewModel.hosts())
        }

    @Test
    fun `each part of the filter narrows the list, and all parts go together`() =
        runTest {
            val viewModel = open().also { watch(it) }
            viewModel.togglePool("node")
            viewModel.toggle(Health.UP)
            viewModel.toggle(Health.UNKNOWN)
            runCurrent()
            assertEquals(listOf("web-1:9100"), viewModel.hosts())

            viewModel.search("web-2")
            runCurrent()
            assertEquals(emptyList<String>(), viewModel.hosts())

            viewModel.clearFilter()
            runCurrent()
            assertEquals(TargetFilter(), viewModel.loaded().content.filter)
            assertEquals(3, viewModel.hosts().size)
        }

    @Test
    fun `the filter survives the end of the process, and the key does not come back`() =
        runTest {
            val saved = SavedStateHandle()
            val viewModel = open(TargetsKey(health = Health.DOWN), saved)
            viewModel.toggle(Health.DOWN)
            viewModel.togglePool("node")
            viewModel.search("web")

            val again = open(TargetsKey(health = Health.DOWN), saved).also { watch(it) }
            assertEquals(TargetFilter(pools = setOf("node"), search = "web"), again.loaded().content.filter)
        }

    @Test
    fun `an error keeps the old list and its time until a refresh works`() =
        runTest {
            val viewModel = open().also { watch(it) }
            source.error = StackError.Unreachable
            clock.now = LISTED_AT.plusSeconds(60)
            viewModel.refresh()
            runCurrent()

            assertEquals(3, viewModel.hosts().size)
            assertEquals(StackError.Unreachable to LISTED_AT, viewModel.loaded().run { problem to time.readAt })

            source.error = null
            source.targets.removeLast()
            viewModel.refresh()
            runCurrent()
            assertEquals(2, viewModel.hosts().size)
            assertEquals(null to clock.now, viewModel.loaded().run { problem to time.readAt })
        }

    @Test
    fun `an error before the first answer fills the screen, and a refresh can solve it`() =
        runTest {
            source.error = StackError.SignedOut
            val viewModel = open().also { watch(it) }
            assertEquals(FeedState.Failed(StackError.SignedOut), viewModel.state.value)

            source.error = null
            viewModel.refresh()
            runCurrent()
            assertEquals(3, viewModel.hosts().size)
        }

    @Test
    fun `a screen that comes back after a login loads again at once, but only if there was a problem`() =
        runTest {
            val viewModel = open().also { watch(it) }
            source.targets.clear()
            viewModel.retryProblem()
            runCurrent()
            assertEquals(3, viewModel.hosts().size)

            source.error = StackError.SignedOut
            viewModel.refresh()
            runCurrent()
            source.error = null
            viewModel.retryProblem()
            runCurrent()
            assertEquals(emptyList<String>(), viewModel.hosts())
        }

    @Test
    fun `a refresh shows that it runs next to the old list`() =
        runTest {
            val gate = GatedSource(source)
            val viewModel = open(from = gate).also { watch(it) }
            assertEquals(FeedState.Loading, viewModel.state.value)
            gate.answer()
            runCurrent()
            assertEquals(false, viewModel.loaded().isRefreshing)

            viewModel.refresh()
            runCurrent()
            assertTrue(viewModel.loaded().isRefreshing)
            assertEquals(3, viewModel.hosts().size)
            gate.answer()
            runCurrent()
            assertEquals(false, viewModel.loaded().isRefreshing)
        }

    @Test
    fun `another profile never shows the list of the profile before it`() =
        runTest {
            val viewModel = open().also { watch(it) }
            profiles.activate(WORK.id)
            runCurrent()
            assertEquals(FeedState.NoProfile, viewModel.state.value)
        }

    @Test
    fun `a screen that comes back loads again, but not after a rotation`() =
        runTest {
            val viewModel = open()
            watch(viewModel).cancel()
            source.targets.clear()

            advanceTimeBy(1.seconds)
            val rotated = watch(viewModel)
            assertEquals(3, viewModel.hosts().size)
            rotated.cancel()

            advanceTimeBy(10.seconds)
            watch(viewModel)
            assertEquals(emptyList<String>(), viewModel.hosts())
        }

    private fun open(
        key: TargetsKey = TargetsKey(),
        saved: SavedStateHandle = SavedStateHandle(),
        from: TargetSource = source,
    ) = TargetsViewModel(
        key = key,
        saved = saved,
        own = profiles.own(),
        source = from,
        conditions = feedConditions(clock),
    )

    private fun TestScope.watch(viewModel: TargetsViewModel): Job =
        backgroundScope.launch { viewModel.state.collect {} }.also { runCurrent() }

    private fun TargetsViewModel.loaded() = state.value as FeedState.Loaded<TargetOverview>

    private fun TargetsViewModel.hosts() =
        loaded().content.pools.flatMap { pool -> pool.items.map { it.target.labels["instance"] } }

    /** Answers when the test says so. */
    private class GatedSource(
        private val source: TargetSource,
    ) : TargetSource {
        private var gate = CompletableDeferred<Unit>()

        fun answer() {
            gate.complete(Unit)
            gate = CompletableDeferred()
        }

        override suspend fun targets(profile: Profile): Outcome<List<ScrapeTarget>> {
            gate.await()
            return source.targets(profile)
        }
    }
}
