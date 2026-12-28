package org.dr460nf1r3.dragoneye.feature.query.console

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.PromqlCatalog
import org.dr460nf1r3.dragoneye.core.query.completion.Completion
import org.dr460nf1r3.dragoneye.core.query.completion.CompletionList
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.withLogRun
import org.dr460nf1r3.dragoneye.core.query.log.withRun
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

/** The suggestions of the view model. */
class ConsoleCompletionTest {
    @get:Rule
    val main = MainDispatcher()

    private val environment = ConsoleEnvironment()

    @Test
    fun `an entry replaces the word at the cursor and closes the list`() =
        runTest {
            val viewModel = shown()
            viewModel.edit("sum(node_l) + 1", cursor = 10)
            pause()
            assertEquals(listOf("node_load1", "node_load5"), viewModel.labels())

            val edit = viewModel.take(viewModel.entry("node_load5"))
            runCurrent()

            assertEquals(CompletionList.Edit("sum(node_load5) + 1", cursor = 14), edit)
            assertEquals("sum(node_load5) + 1", viewModel.expression)
            assertNull(viewModel.suggestions())
        }

    @Test
    fun `the field that repeats an entry does not open the list again`() =
        runTest {
            val viewModel = shown()
            viewModel.type("node_l")
            pause()
            val edit = viewModel.take(viewModel.entry("node_load5"))
            edit?.let { viewModel.edit(it.query, it.cursor) }
            runCurrent()

            assertNull(viewModel.suggestions())
        }

    @Test
    fun `the name of a label is followed by its values`() =
        runTest {
            val viewModel = shown()
            viewModel.edit("up{jo}", cursor = 5)
            pause()
            viewModel.take(viewModel.entry("job"))
            runCurrent()

            assertEquals("up{job=}", viewModel.expression)
            assertEquals(listOf("node", "prometheus"), viewModel.labels())
        }

    @Test
    fun `the names for an old text do not arrive`() =
        runTest {
            val names = SlowCatalog(environment.catalog)
            val viewModel = shown(names)
            viewModel.type("node")
            pause()
            viewModel.type("node_load")
            pause()
            assertEquals(listOf("node", "node_load"), names.pending.keys.toList())

            names.pending.getValue("node").complete(listOf("node_old_answer"))
            runCurrent()
            assertNull(viewModel.suggestions())

            names.pending.getValue("node_load").complete(listOf("node_load1"))
            runCurrent()
            assertEquals(listOf("node_load1"), viewModel.labels())
        }

    @Test
    fun `a word that is typed without a pause is one request`() =
        runTest {
            val names = SlowCatalog(environment.catalog)
            val viewModel = shown(names)
            listOf("nod", "node", "node_").forEach { text ->
                viewModel.type(text)
                advanceTimeBy(TYPING_PAUSE / 2)
            }
            assertEquals(emptySet<String>(), names.pending.keys)

            pause()
            assertEquals(setOf("node_"), names.pending.keys)
        }

    @Test
    fun `the button does not wait for a pause`() =
        runTest {
            val viewModel = shown()
            viewModel.type("node_l")
            viewModel.suggest()
            runCurrent()

            assertEquals(listOf("node_load1", "node_load5"), viewModel.labels())
        }

    @Test
    fun `while the stack answers, the list only has what still fits`() =
        runTest {
            val names = SlowCatalog(environment.catalog)
            val viewModel = shown(names)
            viewModel.type("nod")
            pause()
            names.pending.getValue("nod").complete(listOf("node_load1", "node_load5", "nodata"))
            runCurrent()
            viewModel.type("node_l")
            pause()

            assertEquals(listOf("node_load1", "node_load5"), viewModel.labels())
            assertEquals("node_load5", viewModel.take(viewModel.entry("node_load5"))?.query)
        }

    @Test
    fun `a move of the cursor closes the list, because its place is another one`() =
        runTest {
            val viewModel = shown()
            viewModel.type("node_l")
            pause()
            viewModel.edit("node_l", cursor = 0)
            pause()

            assertNull(viewModel.suggestions())
        }

    @Test
    fun `a short word gives metrics only after the button`() =
        runTest {
            val viewModel = shown()
            viewModel.type("no")
            pause()
            assertFalse("node_load1" in viewModel.labels())

            viewModel.suggest()
            runCurrent()
            assertTrue("node_load1" in viewModel.labels())

            viewModel.closeSuggestions()
            runCurrent()
            assertNull(viewModel.suggestions())
        }

    @Test
    fun `the history of an empty query has no log query`() =
        runTest {
            val logs = """{app="a"}"""
            environment.logs.update(SAMPLE_PROFILE.id) {
                it.withLogRun(logs, Instant.EPOCH).withRun(ConsoleQuery("node_load1 + 1"), Instant.EPOCH)
            }
            val viewModel = shown()
            viewModel.suggest()
            runCurrent()

            assertTrue("node_load1 + 1" in viewModel.labels())
            assertFalse(logs in viewModel.labels())
        }

    @Test
    fun `the button also opens a list without entries, and typing does not`() =
        runTest {
            val viewModel = shown()
            viewModel.edit("up{nothing}", cursor = 10)
            pause()
            assertEquals(false, viewModel.suggestions()?.isVisible)

            viewModel.suggest()
            runCurrent()
            assertEquals(true, viewModel.suggestions()?.isVisible)
        }

    @Test
    fun `without the stack the functions are there with the error`() =
        runTest {
            environment.catalog.error = StackError.Unreachable
            val viewModel = shown()
            viewModel.type("rat")
            pause()

            assertTrue("rate" in viewModel.labels())
            assertEquals(StackError.Unreachable, viewModel.suggestions()?.run { list.error })
        }

    @Test
    fun `an empty editor offers the last queries`() =
        runTest {
            val viewModel = shown()
            viewModel.type("up == 0")
            viewModel.run()
            runCurrent()
            viewModel.show(mode = ConsoleQuery.Mode.GRAPH)
            runCurrent()
            viewModel.type("")
            pause()

            val history = viewModel.entries().filter { it.kind == Completion.Kind.HISTORY }
            assertEquals(listOf("up == 0"), history.map { it.label })
        }

    @Test
    fun `a run closes the list and stops the request for it`() =
        runTest {
            val names = SlowCatalog(environment.catalog)
            val viewModel = shown(names)
            viewModel.type("node_load1")
            pause()
            viewModel.run()
            names.pending.getValue("node_load1").complete(listOf("node_load1"))
            runCurrent()

            assertNull(viewModel.suggestions())
        }

    private fun TestScope.shown(names: PromqlCatalog = environment.catalog): ConsoleViewModel {
        val viewModel = environment.open(names = names)
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    private fun TestScope.pause() {
        advanceTimeBy(TYPING_PAUSE)
        runCurrent()
    }

    private fun ConsoleViewModel.type(text: String) = edit(text, text.length)

    private fun ConsoleViewModel.suggestions() = (state.value as ConsoleState.Open).suggestions

    private fun ConsoleViewModel.entries() = suggestions()?.run { list.entries }.orEmpty()

    private fun ConsoleViewModel.labels() = entries().map { it.label }

    private fun ConsoleViewModel.entry(label: String) = entries().first { it.label == label }

    /** Answers a search for metrics when the test completes it. */
    private class SlowCatalog(
        private val fast: PromqlCatalog,
    ) : PromqlCatalog by fast {
        val pending = mutableMapOf<String, CompletableDeferred<List<String>>>()

        override suspend fun metrics(
            profile: Profile,
            range: TimeRange,
            search: String,
        ): Outcome<List<String>> = Outcome.Success(pending.getOrPut(search) { CompletableDeferred() }.await())
    }
}
