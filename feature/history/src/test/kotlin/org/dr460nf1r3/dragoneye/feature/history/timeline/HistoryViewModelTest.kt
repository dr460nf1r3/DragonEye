package org.dr460nf1r3.dragoneye.feature.history.timeline

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.history.HistoryEnvironment
import org.dr460nf1r3.dragoneye.feature.history.NOW
import org.dr460nf1r3.dragoneye.feature.history.PROFILE
import org.dr460nf1r3.dragoneye.feature.history.filter.HistoryPeriod
import org.dr460nf1r3.dragoneye.feature.history.filter.LastPeriod
import org.dr460nf1r3.dragoneye.feature.history.minutesAgo
import org.dr460nf1r3.dragoneye.feature.history.navigation.HistoryKey
import org.dr460nf1r3.dragoneye.feature.history.occurrence
import org.dr460nf1r3.dragoneye.feature.history.page
import org.dr460nf1r3.dragoneye.feature.history.toFiringAlert
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import kotlin.time.Duration.Companion.seconds

private val UNREACHABLE = Outcome.Failure(StackError.Unreachable)
private val CRITICAL = LabelMatcher(name = "severity", value = "critical")

class HistoryViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val environment =
        HistoryEnvironment { query ->
            when (query.before) {
                null -> page(occurrence(id = 1), occurrence(id = 2), next = 2)
                2L -> page(occurrence(id = 3), occurrence(id = 4), next = 4)
                else -> page(occurrence(id = 5))
            }
        }
    private val queries get() = environment.history.queries

    @Test
    fun `loads page after page until there is none`() =
        runTest {
            val viewModel = shown()
            assertEquals(listOf(1L, 2L), viewModel.ids())

            viewModel.loadMore(start = 2)
            runCurrent()
            assertEquals(listOf(1L, 2L, 3L, 4L), viewModel.ids())

            viewModel.loadMore(start = 4)
            runCurrent()
            assertEquals(listOf(1L, 2L, 3L, 4L, 5L), viewModel.ids())
            assertEquals(null, viewModel.content().next)
        }

    @Test
    fun `all pages have the period of the first one`() =
        runTest {
            val viewModel = shown()
            environment.now = NOW + Duration.ofMinutes(1)
            viewModel.loadMore(start = 2)
            runCurrent()

            val week = TimeRange(start = NOW - Duration.ofDays(7), end = NOW)
            assertEquals(listOf(week to null, week to 2L), queries.map { it.range to it.before })
        }

    @Test
    fun `a request for a page that is already there loads nothing`() =
        runTest {
            val viewModel = shown()
            viewModel.loadMore(start = 2)
            runCurrent()
            viewModel.loadMore(start = 2)
            runCurrent()

            assertEquals(2, queries.size)
        }

    @Test
    fun `an error on a later page keeps the entries and can be retried`() =
        runTest {
            val viewModel = shown()
            val answer = environment.history.answer
            environment.history.answer = { UNREACHABLE }
            viewModel.loadMore(start = 2)
            runCurrent()

            assertEquals(StackError.Unreachable, viewModel.content().moreProblem)
            assertEquals(listOf(1L, 2L), viewModel.ids())

            environment.history.answer = answer
            viewModel.loadMore(start = 2)
            runCurrent()

            assertEquals(null, viewModel.content().moreProblem)
            assertEquals(listOf(1L, 2L, 3L, 4L), viewModel.ids())
        }

    @Test
    fun `a new filter starts with the first page and does not show the old entries`() =
        runTest {
            val viewModel = shown()
            viewModel.loadMore(start = 2)
            runCurrent()
            val slow = CompletableDeferred<Outcome<HistoryPage>>()
            environment.history.answer = { slow.await() }

            viewModel.add(CRITICAL)
            viewModel.add(CRITICAL)
            runCurrent()
            assertEquals(Timeline.Loading, viewModel.open().timeline)

            slow.complete(page(occurrence(id = 9)))
            runCurrent()
            assertEquals(listOf(9L), viewModel.ids())
            assertEquals(listOf(CRITICAL) to null, queries.last().let { it.matchers to it.before })

            viewModel.remove(CRITICAL)
            runCurrent()
            assertEquals(emptyList<LabelMatcher>(), queries.last().matchers)
        }

    @Test
    fun `the filter survives the end of the process`() =
        runTest {
            val saved = SavedStateHandle()
            val dates = HistoryPeriod.Dates(TimeRange(start = minutesAgo(600), end = minutesAgo(500)))
            shown(saved = saved).run {
                show(dates)
                add(CRITICAL)
            }

            val filter = shown(saved = SavedStateHandle(saved.keys().associateWith { saved[it] })).open().filter

            assertEquals(dates to listOf(CRITICAL), filter.period to filter.matchers)
            assertEquals(dates.range, queries.last().range)
        }

    @Test
    fun `the last day ends now`() =
        runTest {
            shown().show(HistoryPeriod.Last(LastPeriod.DAY))
            runCurrent()

            assertEquals(TimeRange(start = NOW - Duration.ofDays(1), end = NOW), queries.last().range)
        }

    @Test
    fun `the key gives the first filter, and the user can change it`() =
        runTest {
            val viewModel = shown(HistoryKey(matchers = listOf(CRITICAL), period = HistoryPeriod.Last(LastPeriod.DAY)))
            val day = TimeRange(start = NOW - Duration.ofDays(1), end = NOW)
            assertEquals(day to listOf(CRITICAL), queries.last().let { it.range to it.matchers })

            viewModel.remove(CRITICAL)
            runCurrent()
            assertEquals(day to emptyList<LabelMatcher>(), queries.last().let { it.range to it.matchers })
        }

    @Test
    fun `the history of one alert asks for its fingerprint`() =
        runTest {
            shown(HistoryKey("abc"))

            assertEquals(Fingerprint("abc"), queries.single().fingerprint)
        }

    @Test
    fun `an ended session hides the entries`() =
        runTest {
            val viewModel = shown()
            environment.history.answer = { Outcome.Failure(StackError.SignedOut) }
            viewModel.refresh()
            runCurrent()

            assertEquals(Timeline.Failed(StackError.SignedOut), (viewModel.state.value as HistoryState.Open).timeline)
        }

    @Test
    fun `another network loads a failed history again, but not a current one`() =
        runTest {
            environment.history.answer = { UNREACHABLE }
            shown()
            environment.network.change(NetworkState.NONE)
            advanceTimeBy(2.seconds)
            assertEquals(2, queries.size)

            environment.history.answer = { page(occurrence(id = 1)) }
            environment.network.change(NetworkState.CONNECTED)
            advanceTimeBy(2.seconds)
            environment.network.change(NetworkState.NONE)
            advanceTimeBy(2.seconds)
            assertEquals(3, queries.size)
        }

    @Test
    fun `a refresh that fails keeps the entries and says why`() =
        runTest {
            val viewModel = shown()
            environment.history.answer = { UNREACHABLE }
            viewModel.refresh()
            runCurrent()

            assertEquals(StackError.Unreachable, viewModel.content().problem)
            assertEquals(listOf(1L, 2L), viewModel.ids())
            assertTrue(!viewModel.content().isRefreshing)
        }

    /** A list without entries would say that there was no such alert. */
    @Test
    fun `a filter that the relay refuses is an error, and the user can remove it`() =
        runTest {
            val refusal = StackError.Server(400, "A matcher of the query is not valid or too long")
            val answer = environment.history.answer
            environment.history.answer = { query ->
                if (query.matchers.isEmpty()) answer(query) else Outcome.Failure(refusal)
            }
            val viewModel = shown()

            viewModel.add(CRITICAL)
            runCurrent()
            assertEquals(Timeline.Failed(refusal), viewModel.open().timeline)

            viewModel.remove(CRITICAL)
            runCurrent()
            assertEquals(listOf(1L, 2L), viewModel.ids())
        }

    @Test
    fun `a first page that fails can be tried again`() =
        runTest {
            val answer = environment.history.answer
            environment.history.answer = { UNREACHABLE }
            val viewModel = shown()
            assertEquals(Timeline.Failed(StackError.Unreachable), viewModel.open().timeline)

            environment.history.answer = answer
            viewModel.refresh()
            runCurrent()
            assertEquals(listOf(1L, 2L), viewModel.ids())
        }

    @Test
    fun `an alert without an end fires only if Alertmanager has it`() =
        runTest {
            val firing = occurrence(id = 1, end = null)
            val ended = occurrence(id = 2, end = null)
            val before = occurrence(id = 3, end = null)
            environment.history.answer = { page(firing, ended, before, occurrence(id = 4)) }
            environment.alerts.alerts +=
                listOf(
                    firing.toFiringAlert(startedAt = firing.startedAt.plusNanos(5)),
                    before.toFiringAlert(startedAt = NOW),
                )

            assertEquals(
                listOf(Ending.Firing, Ending.Missed, Ending.Missed, Ending.Resolved(minutesAgo(230))),
                shown().content().entries.map { it.ending },
            )
        }

    @Test
    fun `without Alertmanager the end stays open`() =
        runTest {
            environment.history.answer = { page(occurrence(id = 1, end = null)) }
            environment.alerts.error = StackError.Unreachable

            val entry = shown().content().entries.single()

            assertEquals(Ending.Unchecked, entry.ending)
            assertEquals(null, entry.durationAt(NOW))
        }

    @Test
    fun `a short visit to another app keeps the pages, and a long one loads the list again`() =
        runTest {
            val viewModel = environment.open()
            val visible = MutableStateFlow(true)
            backgroundScope.launch { visible.collectLatest { if (it) viewModel.state.collect {} } }
            runCurrent()
            viewModel.loadMore(start = 2)
            runCurrent()

            environment.now = NOW + Duration.ofMinutes(4)
            leaveAndReturn(visible)
            assertEquals(4, viewModel.ids().size)

            environment.now = NOW + Duration.ofMinutes(6)
            leaveAndReturn(visible)
            assertEquals(2, viewModel.ids().size)
        }

    @Test
    fun `a profile without a relay has no history, and nothing is asked`() =
        runTest {
            environment.profiles.save(PROFILE.copy(relayUrl = null))
            val viewModel = shown()
            assertEquals(HistoryState.NoRelay, viewModel.state.value)
            assertEquals(0, queries.size)

            environment.profiles.save(PROFILE)
            runCurrent()
            assertEquals(listOf(1L, 2L), viewModel.ids())
        }

    @Test
    fun `without a profile there is no history`() =
        runTest {
            environment.profiles.delete(PROFILE.id)

            assertEquals(HistoryState.NoProfile, shown().state.value)
        }

    private fun TestScope.shown(
        key: HistoryKey = HistoryKey(),
        saved: SavedStateHandle = SavedStateHandle(),
    ): HistoryViewModel {
        val viewModel = environment.open(key, saved)
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    private fun TestScope.leaveAndReturn(visible: MutableStateFlow<Boolean>) {
        visible.value = false
        advanceTimeBy(10.seconds)
        visible.value = true
        runCurrent()
    }

    private fun HistoryViewModel.open() = state.value as HistoryState.Open

    private fun HistoryViewModel.content() = open().timeline as Timeline.Content

    private fun HistoryViewModel.ids() = content().entries.map { it.occurrence.id }
}
