package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState as State

private val GRAPH = ConsoleQuery("up", ConsoleQuery.Mode.GRAPH)
private val DAY = TimeWindow(from = "now-24h", to = "now")
private val WEEK = TimeWindow(from = "now-7d", to = "now")
private val QUERY_ERROR = StackError.QueryFailed("parse error: unclosed left parenthesis")

class ConsoleViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val environment = ConsoleEnvironment()

    @Test
    fun `a link runs its query one time, as soon as the width is known`() =
        runTest {
            val viewModel = shown(GRAPH, width = null)
            assertTrue(environment.viewer.views.isEmpty())

            viewModel.measure(CONSOLE_WIDTH)
            runCurrent()
            viewModel.measure(CONSOLE_WIDTH + 1)
            runCurrent()
            environment.answer(ready(CONSOLE_TABLE))
            runCurrent()

            val view = environment.viewer.views.single()
            assertEquals(listOf(CONSOLE_WIDTH), view.widths.values.toList())
            assertEquals("up", viewModel.expression)
            assertEquals(GRAPH, viewModel.answer()?.query)
            assertEquals(CONSOLE_RANGE, viewModel.answer()?.range)
            assertEquals(listOf(QueryLog.Past("up", ConsoleQuery.Mode.GRAPH, CONSOLE_NOW)), past())
        }

    @Test
    fun `a table starts with the value, because a phone does not show all columns`() =
        runTest {
            val viewModel = shown(ConsoleQuery("up"))
            environment.answer(ready(CONSOLE_TABLE))
            runCurrent()
            assertEquals(listOf("Value", "instance", "job", "Time"), viewModel.columns())

            environment.answer(ready(series("web-1") { 1.0 }))
            viewModel.show(mode = ConsoleQuery.Mode.GRAPH)
            runCurrent()
            assertEquals(listOf("Time", "Value"), viewModel.columns())
        }

    @Test
    fun `without a link nothing runs, and a blank query does not run`() =
        runTest {
            val viewModel = shown()
            viewModel.type("  ")
            viewModel.run()
            runCurrent()

            assertEquals(ConsoleResult(), viewModel.open().result)
            assertTrue(environment.viewer.views.isEmpty())
            assertTrue(past().isEmpty())
        }

    @Test
    fun `a second run stops the first`() =
        runTest {
            val viewModel = shown()
            viewModel.type("first")
            viewModel.run()
            runCurrent()
            viewModel.type("second")
            viewModel.run()
            runCurrent()
            assertEquals(1, environment.viewer.panelStates.subscriptionCount.value)

            environment.answer(ready(CONSOLE_TABLE))
            runCurrent()

            assertEquals("second", viewModel.answer()?.run { query.expression })
            assertEquals(listOf("second", "first"), past().map { it.expression })
        }

    @Test
    fun `stop ends the request and keeps the last result`() =
        runTest {
            val viewModel = shown(GRAPH)
            environment.answer(ready(CONSOLE_TABLE))
            runCurrent()
            environment.forgetAnswer()
            viewModel.type("slow")
            viewModel.run()
            runCurrent()
            assertTrue(viewModel.open().result.isRunning)

            viewModel.stop()
            runCurrent()

            assertFalse(viewModel.open().result.isRunning)
            assertEquals("up", viewModel.answer()?.run { query.expression })
            assertEquals(0, environment.viewer.panelStates.subscriptionCount.value)
        }

    @Test
    fun `an error keeps the last result, and the next run removes the error`() =
        runTest {
            val viewModel = shown(GRAPH)
            environment.answer(ready(CONSOLE_TABLE))
            runCurrent()
            environment.answer(State.Failed(QUERY_ERROR))
            viewModel.type("sum(")
            viewModel.run()
            runCurrent()
            assertEquals(QUERY_ERROR, viewModel.open().result.problem)
            assertEquals("up", viewModel.answer()?.run { query.expression })

            environment.forgetAnswer()
            viewModel.run()
            runCurrent()
            assertNull(viewModel.open().result.problem)
        }

    @Test
    fun `without a session the last result is gone, because the next user can be another one`() =
        runTest {
            val viewModel = shown(GRAPH)
            environment.answer(ready(CONSOLE_TABLE))
            runCurrent()
            environment.answer(State.Failed(StackError.SignedOut))
            viewModel.run()
            runCurrent()

            assertEquals(ConsoleResult(problem = StackError.SignedOut), viewModel.open().result)
        }

    @Test
    fun `another mode or period runs the same query again`() =
        runTest {
            val viewModel = shown(ConsoleQuery("up"))
            environment.answer(ready(CONSOLE_TABLE))
            viewModel.show(mode = ConsoleQuery.Mode.GRAPH)
            viewModel.show(window = DAY)
            viewModel.show(window = DAY)
            runCurrent()

            val day = GRAPH.copy(window = DAY)
            assertEquals(day, viewModel.open().query)
            assertEquals(day, viewModel.answer()?.query)
            assertEquals(listOf(ConsoleQuery.Mode.GRAPH, ConsoleQuery.Mode.TABLE), past().map { it.mode })
        }

    @Test
    fun `another mode does not run a text that never ran`() =
        runTest {
            val viewModel = shown(ConsoleQuery("up"))
            runCurrent()
            viewModel.type("sum(")
            viewModel.show(mode = ConsoleQuery.Mode.GRAPH)
            runCurrent()

            assertEquals(ConsoleQuery.Mode.GRAPH, viewModel.open().query.mode)
            assertEquals(1, environment.viewer.views.size)
        }

    @Test
    fun `a new process has the text and the result again, but the history has no new run`() =
        runTest {
            val saved = SavedStateHandle()
            val before = shown(GRAPH, saved)
            before.show(window = WEEK)
            runCurrent()
            before.type("up + 1")
            environment.logs.update(SAMPLE_PROFILE.id) { QueryLog() }

            environment.answer(ready(CONSOLE_TABLE))
            val after = shown(GRAPH, saved.copied())

            assertEquals("up + 1", after.expression)
            assertEquals(WEEK, after.open().query.window)
            assertEquals("up", after.answer()?.run { query.expression })
            assertTrue(past().isEmpty())
        }

    @Test
    fun `a saved query has the trimmed name, and its name is known after that`() =
        runTest {
            environment.save(QueryLog.Saved(name = "Targets", expression = "up", mode = ConsoleQuery.Mode.TABLE))
            val viewModel = shown(ConsoleQuery("up == 0"))
            assertEquals(setOf("Targets"), viewModel.open().savedNames)

            viewModel.save(" Down ")
            runCurrent()

            assertEquals(setOf("Down", "Targets"), viewModel.open().savedNames)
            val down = QueryLog.Saved(name = "Down", expression = "up == 0", mode = ConsoleQuery.Mode.TABLE)
            assertTrue(
                down in
                    environment.logs
                        .log(SAMPLE_PROFILE.id)
                        .first()
                        .saved,
            )
        }

    /** The result already says it, and a second message would cover its button. */
    @Test
    fun `a query without a session gives no message about the history`() =
        runTest {
            environment.logs.error = StackError.SignedOut
            val viewModel = shown(ConsoleQuery("up"))
            environment.answer(ready(CONSOLE_TABLE))
            runCurrent()
            assertEquals(null, viewModel.open().notice)

            viewModel.save("Up")
            runCurrent()
            assertEquals(ConsoleNotice.NotKept(StackError.SignedOut), viewModel.open().notice)
        }

    @Test
    fun `a query that the phone cannot keep still runs, and the reason is there`() =
        runTest {
            environment.logs.error = StackError.StorageFailed
            val viewModel = shown(ConsoleQuery("up"))
            environment.answer(ready(CONSOLE_TABLE))
            runCurrent()
            assertEquals("up", viewModel.answer()?.run { query.expression })
            assertEquals(ConsoleNotice.NotKept(StackError.StorageFailed), viewModel.open().notice)

            viewModel.forgetNotice()
            viewModel.save("Up")
            runCurrent()
            assertEquals(ConsoleNotice.NotKept(StackError.StorageFailed), viewModel.open().notice)
            assertEquals(emptySet<String>(), viewModel.open().savedNames)

            environment.logs.error = null
            viewModel.save(" Up ")
            runCurrent()
            assertEquals(ConsoleNotice.Saved("Up"), viewModel.open().notice)
        }

    @Test
    fun `another profile keeps the text, but not the result`() =
        runTest {
            val viewModel = shown(GRAPH)
            environment.answer(ready(CONSOLE_TABLE))
            runCurrent()

            val other = SAMPLE_PROFILE.copy(id = ProfileId("work"))
            environment.profiles.save(other)
            environment.profiles.activate(other.id)
            runCurrent()

            assertEquals(ConsoleResult(), viewModel.open().result)
            assertEquals("up", viewModel.open().query.expression)
            assertEquals(1, environment.viewer.views.size)
        }

    @Test
    fun `without a profile there is no console, and a link runs after the first one is there`() =
        runTest {
            environment.profiles.delete(SAMPLE_PROFILE.id)
            val viewModel = shown(GRAPH)
            assertEquals(ConsoleState.NoProfile, viewModel.state.value)

            environment.profiles.save(SAMPLE_PROFILE)
            runCurrent()
            assertEquals(1, environment.viewer.views.size)
        }

    private suspend fun past() =
        environment.logs
            .log(SAMPLE_PROFILE.id)
            .first()
            .past

    private fun TestScope.shown(
        query: ConsoleQuery? = null,
        saved: SavedStateHandle = SavedStateHandle(),
        width: Int? = CONSOLE_WIDTH,
    ): ConsoleViewModel {
        val viewModel = environment.open(query, saved)
        width?.let(viewModel::measure)
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    // The new process only gets what the old one saved.
    private fun SavedStateHandle.copied() = SavedStateHandle(keys().associateWith { get<Any>(it) })

    private fun ConsoleViewModel.type(text: String) = edit(text, text.length)

    private fun ConsoleViewModel.open() = state.value as ConsoleState.Open

    private fun ConsoleViewModel.columns() =
        answer()?.run {
            data.frames
                .single()
                .fields
                .map { it.name }
        }

    private fun ConsoleViewModel.answer() = open().result.answer
}
