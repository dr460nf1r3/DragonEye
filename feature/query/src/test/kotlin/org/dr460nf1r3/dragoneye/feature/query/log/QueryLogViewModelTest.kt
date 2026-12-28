package org.dr460nf1r3.dragoneye.feature.query.log

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery.Mode
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.startSession
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class QueryLogViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val environment = QueryLogEnvironment()

    @Test
    fun `without a profile there is no log`() =
        runTest {
            assertEquals(QueryLogState.NoProfile, shown(QueryLogEnvironment(profiles = emptyArray())).state.value)
        }

    @Test
    fun `shows the queries of the active profile`() =
        runTest {
            environment.run("up")
            environment.save(name = "Up", expression = "up", mode = Mode.GRAPH)
            environment.run("down", profile = WORK.id)
            val viewModel = shown()
            assertEquals(listOf("up"), viewModel.past())
            assertEquals(listOf("Up" to Mode.GRAPH), viewModel.content().saved.map { it.entry.name to it.mode })

            environment.profiles.activate(WORK.id)
            val ofWork = shown()
            assertEquals(listOf("down"), ofWork.past())
            assertEquals(emptyList<LoggedQuery>(), ofWork.content().saved)
        }

    @Test
    fun `an undo does not give a query to the next user of the profile`() =
        runTest {
            environment.sessions.startSession(SAMPLE_PROFILE.id, "dragon")
            environment.run("up")
            val viewModel = shown()
            viewModel.deletePast("up")
            runCurrent()
            val deletion = checkNotNull(viewModel.content().deletion)

            environment.sessions.startSession(SAMPLE_PROFILE.id, "kim")
            viewModel.undo(deletion)
            runCurrent()

            assertEquals(QueryLogState.NoProfile, viewModel.state.value)
            assertEquals(emptyList<String>(), shown().past())
        }

    @Test
    fun `the log queries are in the lists, also without a data source for them`() =
        runTest {
            environment.run("up")
            environment.runLogs("{}")

            assertEquals(listOf("{}", "up"), shown().past())
        }

    @Test
    fun `an undo keeps the language of a query`() =
        runTest {
            val logs = """{app="a"}"""
            environment.run("up")
            environment.runLogs(logs)
            val viewModel = shown()

            viewModel.deletePast(logs)
            assertEquals(listOf("up"), viewModel.past())
            viewModel.undoLast()

            val languages = environment.log().past.map { it.expression to it.language }
            assertEquals(listOf(logs to QueryLanguage.LOGQL, "up" to QueryLanguage.PROMQL), languages)
        }

    @Test
    fun `undo puts a query back in its place and keeps one that ran in the meantime`() =
        runTest {
            listOf("a", "b", "c").forEach { environment.run(it) }
            val viewModel = shown()
            viewModel.deletePast("b")
            assertEquals(listOf("c", "a"), viewModel.past())

            environment.run("new")
            viewModel.undoLast()

            assertEquals(listOf("new", "c", "b", "a"), viewModel.past())
            assertEquals(null, viewModel.content().deletion)
        }

    @Test
    fun `undo does not add a query again that ran in the meantime`() =
        runTest {
            listOf("a", "b").forEach { environment.run(it) }
            val viewModel = shown()
            viewModel.deletePast("a")
            environment.run("a")
            val newest = environment.log().past.first()
            viewModel.undoLast()

            assertEquals(listOf("a", "b"), viewModel.past())
            assertEquals(newest, environment.log().past.first())
        }

    @Test
    fun `undo does not make the history longer than its limit`() =
        runTest {
            repeat(100) { environment.run("q$it") }
            val viewModel = shown()
            viewModel.deletePast("q50")
            environment.run("new")
            viewModel.undoLast()

            assertEquals(100, viewModel.past().size)
            assertEquals("new" to "q1", viewModel.past().first() to viewModel.past().last())
        }

    @Test
    fun `undo gives a saved query back`() =
        runTest {
            environment.save(name = "Load", expression = "node_load1", mode = Mode.GRAPH)
            environment.save(name = "Up", expression = "up")
            val before = environment.log()
            val viewModel = shown()
            viewModel.deleteSaved("Load")
            assertEquals(listOf("Up"), environment.log().saved.map { it.name })

            viewModel.undoLast()
            assertEquals(before, environment.log())
        }

    @Test
    fun `undo does not replace a query that got the same name in the meantime`() =
        runTest {
            environment.save(name = "Load", expression = "node_load1")
            val viewModel = shown()
            viewModel.deleteSaved("Load")
            environment.save(name = "Load", expression = "node_load15")
            viewModel.undoLast()

            assertEquals(listOf("node_load15"), environment.log().saved.map { it.expression })
        }

    @Test
    fun `deletes the history of this profile and keeps the saved queries`() =
        runTest {
            environment.run("up")
            environment.run("down", profile = WORK.id)
            environment.save(name = "Up", expression = "up")
            val viewModel = shown()
            viewModel.deleteHistory()
            runCurrent()

            assertEquals(emptyList<String>(), viewModel.past())
            assertEquals(listOf("Up"), viewModel.content().saved.map { it.entry.name })
            assertEquals(1, environment.log(WORK.id).past.size)
        }

    @Test
    fun `after the history is deleted, undo cannot bring one query of it back`() =
        runTest {
            listOf("a", "b").forEach { environment.run(it) }
            val viewModel = shown()
            viewModel.deletePast("a")
            viewModel.deleteHistory()
            runCurrent()

            assertEquals(null, viewModel.content().deletion)
        }

    /** The profile can be deleted by then, and its queries are gone with it. */
    @Test
    fun `offers no undo for a query of another profile`() =
        runTest {
            environment.run("up")
            val viewModel = shown()
            viewModel.deletePast("up")
            environment.profiles.delete(HOME.id)
            runCurrent()

            assertEquals(QueryLogState.NoProfile, viewModel.state.value)
        }

    @Test
    fun `the end of an old message does not take the undo of the next deletion away`() =
        runTest {
            listOf("a", "b").forEach { environment.run(it) }
            val viewModel = shown()
            viewModel.deletePast("a")
            val first = viewModel.content().deletion!!
            viewModel.deletePast("b")
            viewModel.forget(first)
            runCurrent()
            val second = viewModel.content().deletion!!
            assertEquals("b", second.query.expression)

            viewModel.forget(second)
            runCurrent()
            assertEquals(null, viewModel.content().deletion)
        }

    @Test
    fun `a query that the phone cannot delete has no undo, and the reason is there until its message is gone`() =
        runTest {
            environment.run("up")
            val viewModel = shown()
            environment.store.error = StackError.StorageFailed
            viewModel.deletePast("up")
            assertEquals(listOf("up"), viewModel.past())
            assertEquals(null, viewModel.content().deletion)
            assertEquals(StackError.StorageFailed, viewModel.content().refusal?.error)

            viewModel.forgetRefusal()
            viewModel.deleteHistory()
            runCurrent()
            assertEquals(listOf("up"), viewModel.past())
            assertEquals(StackError.StorageFailed, viewModel.content().refusal?.error)

            environment.store.error = null
            viewModel.deletePast("up")
            assertEquals(null, viewModel.content().refusal?.error)
        }

    @Test
    fun `an undo that fails can be repeated`() =
        runTest {
            environment.run("up")
            val viewModel = shown()
            viewModel.deletePast("up")
            environment.store.error = StackError.StorageFailed
            viewModel.undoLast()
            assertEquals(StackError.StorageFailed, viewModel.content().deletion?.problem)

            environment.store.error = null
            viewModel.undoLast()
            assertEquals(listOf("up"), viewModel.past())
            assertEquals(null, viewModel.content().deletion)
        }

    private fun TestScope.shown(environment: QueryLogEnvironment = this@QueryLogViewModelTest.environment) =
        environment.open().also { viewModel ->
            backgroundScope.launch { viewModel.state.collect {} }
            runCurrent()
        }

    private fun QueryLogViewModel.content() = state.value as QueryLogState.Content

    private fun QueryLogViewModel.past() = content().past.map { it.entry.expression }

    context(scope: TestScope)
    private fun QueryLogViewModel.deletePast(expression: String) {
        delete(content().past.single { it.entry.expression == expression })
        scope.runCurrent()
    }

    context(scope: TestScope)
    private fun QueryLogViewModel.deleteSaved(name: String) {
        delete(content().saved.single { it.entry.name == name })
        scope.runCurrent()
    }

    context(scope: TestScope)
    private fun QueryLogViewModel.undoLast() {
        undo(content().deletion!!)
        scope.runCurrent()
    }
}
