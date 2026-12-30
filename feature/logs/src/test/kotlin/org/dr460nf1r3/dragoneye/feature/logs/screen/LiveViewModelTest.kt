package org.dr460nf1r3.dragoneye.feature.logs.screen

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.TailEnd
import org.dr460nf1r3.dragoneye.core.logs.logql.FilterPlace
import org.dr460nf1r3.dragoneye.core.logs.logql.LineFilterRequest
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState.Phase
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_PROFILE
import org.dr460nf1r3.dragoneye.feature.logs.LogsEnvironment
import org.dr460nf1r3.dragoneye.feature.logs.NODE
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private val YESTERDAY = TimeWindow(from = "now-2d", to = "now-1d")

/** The live tail in the log screen. `LiveRunsTest` has the tail itself. */
class LiveViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val environment = LogsEnvironment()
    private val tails = environment.source.tails

    @Test
    fun `live runs the query, opens a tail and is one entry of the history`() =
        runTest {
            val model = shown()
            model.drafts.write(LogDraft().copy(expression = NODE))
            model.goLive()

            assertEquals(Phase.OPEN, model.phase())
            assertEquals(1, tails.starts.size)
            val log = environment.logs.log(LOGS_PROFILE.id).first()
            assertEquals(listOf(NODE), log.past.map { it.expression })
            model.stop()
        }

    @Test
    fun `a period that is over becomes the last hour`() =
        runTest {
            val model = shown(LogSearch(NODE, YESTERDAY))
            model.goLive()

            assertEquals(LogSearch.LAST_HOUR, model.drafts.current.window)
            assertEquals(Phase.OPEN, model.phase())
            model.stop()
        }

    @Test
    fun `a filter, another period and a refresh continue the tail`() =
        runTest {
            val model = shown(LogSearch(NODE))
            model.goLive()

            model
                .filter(
                    LineFilterRequest(label = "level", value = "info", place = FilterPlace.SELECTOR, isWanted = true),
                )
            wait()
            model.show(TimeWindow(from = "now-6h", to = "now"))
            wait()
            model.refresh()
            wait()

            assertEquals(4 to 1, tails.starts.size to tails.openCount)
            assertEquals(Phase.OPEN, model.phase())
            model.stop()
        }

    @Test
    fun `a period that is over and a query for numbers end the tail`() =
        runTest {
            val model = shown(LogSearch(NODE))
            model.goLive()
            model.show(YESTERDAY)
            wait()
            assertEquals(LiveState(), model.open().live)

            model.goLive()
            model.run(LogDraft(expression = "rate($NODE[5m])", mode = LogDraft.Mode.CODE))
            wait()
            assertEquals(LiveState(), model.open().live)
            assertEquals(0, tails.openCount)
        }

    @Test
    fun `a new try repeats the query of the tail and not the text of the editor`() =
        runTest {
            val model = shown(LogSearch(NODE))
            model.goLive()
            tails.end(TailEnd.TooManyTails)
            runCurrent()
            assertEquals(LiveState(end = TailEnd.TooManyTails), model.open().live)
            model.drafts.type("half of a que")

            model.live.retry()
            wait()

            assertEquals(Phase.OPEN, model.phase())
            assertEquals(NODE, environment.sent.last())
            model.stop()
        }

    @Test
    fun `another profile ends the tail and removes its lines`() =
        runTest {
            val model = shown(LogSearch(NODE))
            model.goLive()

            environment.activateWork()
            wait()

            assertEquals(0, tails.openCount)
            assertEquals(null, (model.state.value as? LogsState.Open)?.run { result.answer })
        }

    private fun TestScope.shown(link: LogSearch? = null): LogsViewModel {
        val model = environment.open(link)
        backgroundScope.launch { model.state.collect {} }
        runCurrent()
        return model
    }

    private fun LogsViewModel.open(): LogsState.Open = state.value as LogsState.Open

    private fun LogsViewModel.phase(): Phase = open().live.phase

    context(scope: TestScope)
    private fun LogsViewModel.goLive() {
        live.start()
        scope.wait()
    }

    // The list changes at most each quarter of a second.
    private fun TestScope.wait() {
        runCurrent()
        advanceTimeBy(300)
        runCurrent()
    }
}
