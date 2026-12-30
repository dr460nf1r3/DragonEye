package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.completion.CompletionList
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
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
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState as State

private const val LINES = """{app="web"}"""
private val NUMBERS = ConsoleQuery("""rate({app="web"}[5m])""", ConsoleQuery.Mode.GRAPH, language = QueryLanguage.LOGQL)
private val DAY = TimeWindow(from = "now-24h", to = "now")

/** The console with the second language. */
class ConsoleLogqlTest {
    @get:Rule
    val main = MainDispatcher()

    private val profile = SAMPLE_PROFILE.copy(lokiUid = "loki")
    private val environment = ConsoleEnvironment(profile)

    @Test
    fun `each language keeps its text, and both have the same mode and period`() =
        runTest {
            val model = shown(ConsoleQuery("up"))
            assertEquals(CompletionList.Edit("", cursor = 0), model.show(QueryLanguage.LOGQL))
            model.type("rate(")
            model.show(mode = ConsoleQuery.Mode.GRAPH, window = DAY)

            assertEquals(CompletionList.Edit("up", cursor = 2), model.show(QueryLanguage.PROMQL))
            runCurrent()
            assertEquals(ConsoleQuery("up", ConsoleQuery.Mode.GRAPH, DAY), model.open().query)
            assertEquals("rate(", model.show(QueryLanguage.LOGQL)?.query)
            assertNull(model.show(QueryLanguage.LOGQL))
        }

    @Test
    fun `the text of the other language is there again after the end of the process`() =
        runTest {
            val saved = SavedStateHandle()
            val before = shown(ConsoleQuery("up"), saved)
            before.show(QueryLanguage.LOGQL)
            before.type("rate(")

            val after = shown(ConsoleQuery("up"), SavedStateHandle(saved.keys().associateWith { saved.get<Any>(it) }))

            assertEquals("rate(", after.expression)
            assertEquals("up", after.show(QueryLanguage.PROMQL)?.query)
        }

    /** The same text can be valid in both languages. */
    @Test
    fun `a change of the language runs nothing and keeps the result`() =
        runTest {
            val model = shown(ConsoleQuery("vector(1)"))
            environment.answer(ready(CONSOLE_TABLE))
            runCurrent()
            model.show(QueryLanguage.LOGQL)
            model.type("vector(1)")
            model.show(mode = ConsoleQuery.Mode.GRAPH)
            runCurrent()

            assertEquals(1, environment.viewer.views.size)
            assertEquals(QueryLanguage.PROMQL, model.shownAnswer()?.run { query.language })
        }

    @Test
    fun `a query for numbers runs on the source of its link, and the history has its language`() =
        runTest {
            shown(NUMBERS.copy(source = "other"))

            assertEquals("other", sentTo())
            val past =
                environment.logs
                    .log(profile.id)
                    .first()
                    .past
                    .single()
            assertEquals(QueryLanguage.LOGQL to ConsoleQuery.Mode.GRAPH, past.language to past.mode)
        }

    @Test
    fun `a query for lines sends nothing and keeps the result for another text`() =
        runTest {
            val model = shown(NUMBERS)
            environment.answer(ready(CONSOLE_TABLE))
            runCurrent()
            model.type(LINES)
            model.run()
            runCurrent()

            assertTrue(model.open().run { result.isRefused(query) })
            assertEquals(1, environment.viewer.views.size)
            assertEquals(1, history().size)
            model.type("$LINES |")
            runCurrent()
            assertFalse(model.open().run { result.isRefused(query) })
            assertEquals(NUMBERS, model.shownAnswer()?.query)

            model.type(NUMBERS.expression)
            model.run()
            model.type(LINES)
            runCurrent()
            assertFalse("Only the last run counts", model.open().run { result.isRefused(query) })
        }

    /** Otherwise the result of the old query would replace the card. */
    @Test
    fun `a query for lines stops the one before it`() =
        runTest {
            val model = shown(NUMBERS)
            model.type(LINES)
            model.run()
            runCurrent()

            assertFalse(model.open().result.isRunning)
            assertEquals(0, environment.viewer.panelStates.subscriptionCount.value)
        }

    @Test
    fun `a query for lines is saved for the log screen`() =
        runTest {
            val model = shown(NUMBERS)
            model.save("Numbers")
            model.type(LINES)
            model.save("Lines")
            runCurrent()

            val saved =
                environment.logs
                    .log(profile.id)
                    .first()
                    .saved
            assertEquals(listOf(null, ConsoleQuery.Mode.GRAPH), saved.map { it.mode })
        }

    @Test
    fun `without a data source a link waits for one`() =
        runTest {
            environment.profiles.save(profile.copy(lokiUid = null))
            val model = shown(NUMBERS)
            assertFalse(model.open().hasSource)
            assertEquals(0, environment.viewer.views.size)

            environment.profiles.save(profile)
            runCurrent()

            assertTrue(model.open().hasSource)
            assertEquals("loki", sentTo())
        }

    @Test
    fun `the suggestions are of the language of the query`() =
        runTest {
            environment.logs.update(profile.id) { log ->
                log
                    .withRun(ConsoleQuery("up"), CONSOLE_NOW)
                    .withRun(NUMBERS, CONSOLE_NOW)
                    .withLogRun(LINES, CONSOLE_NOW)
            }
            val model = shown()
            model.show(QueryLanguage.LOGQL)
            model.suggest()
            runCurrent()
            assertEquals(NUMBERS.expression, model.labels().first())
            assertTrue("count_over_time" in model.labels())

            model.edit("rate({ap})", cursor = 8)
            model.suggest()
            runCurrent()
            assertEquals(listOf("app"), model.labels())
            assertEquals(emptyList<String>(), environment.catalog.requests)
        }

    /** A parser can make a label from a line that an attacker wrote. */
    @Test
    fun `hidden signs of a label are visible in the result`() =
        runTest {
            val model = shown(NUMBERS.copy(mode = ConsoleQuery.Mode.TABLE))
            val names = Column.Texts(listOf("web\u202e", "", null))
            val fields =
                CONSOLE_TABLE.fields.map { if (it.name == "job") it.copy(name = "j\u200bob", column = names) else it }
            environment.answer(ready(CONSOLE_TABLE.copy(fields = fields)))
            runCurrent()

            val shown = checkNotNull(model.shownAnswer()).run { data.frames.single().fields[2] }
            assertEquals("j\\u200bob", shown.name.lowercase())
            assertEquals(listOf("web\\u202e", "", null), (shown.column as Column.Texts).values.map { it?.lowercase() })
        }

    @Test
    fun `an error of Loki keeps the last result`() =
        runTest {
            val error = StackError.QueryFailed("maximum number of series (500) reached for a single query")
            val model = shown(NUMBERS)
            environment.answer(ready(CONSOLE_TABLE))
            runCurrent()
            environment.answer(State.Failed(error))
            model.run()
            runCurrent()

            assertEquals(error, model.open().result.problem)
        }

    private fun sentTo(): String {
        val panel =
            environment.viewer.views
                .last()
                .run {
                    resolved.rows
                        .single()
                        .panels
                        .single()
                }
        return panel.targets.single().sourceUid
    }

    private suspend fun history() =
        environment.logs
            .log(profile.id)
            .first()
            .past

    private fun TestScope.shown(
        query: ConsoleQuery? = null,
        saved: SavedStateHandle = SavedStateHandle(),
    ): ConsoleViewModel {
        val model = environment.open(query, saved)
        model.measure(CONSOLE_WIDTH)
        backgroundScope.launch { model.state.collect {} }
        runCurrent()
        return model
    }

    private fun ConsoleViewModel.type(text: String) = edit(text, text.length)

    private fun ConsoleViewModel.open() = state.value as ConsoleState.Open

    private fun ConsoleViewModel.shownAnswer() = open().run { result.answer }

    private fun ConsoleViewModel.labels() = open().suggestions?.run { list.entries.map { it.label } }.orEmpty()
}
