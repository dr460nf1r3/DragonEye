package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.logs.logql.FilterPlace
import org.dr460nf1r3.dragoneye.core.logs.logql.LineFilterRequest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.queryview.KeptNotice
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_NOW
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_PROFILE
import org.dr460nf1r3.dragoneye.feature.logs.LogsEnvironment
import org.dr460nf1r3.dragoneye.feature.logs.NODE
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.Duration

class LogsViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val environment = LogsEnvironment()

    @Test
    fun `a link runs at once, with its period`() =
        runTest {
            val model = shown(LogSearch(NODE, TimeWindow(from = "now-6h", to = "now-2m")))

            val query = environment.source.queries.single()
            assertEquals(NODE to "loki", query.expression to query.source)
            assertEquals(Duration.ofMinutes(358), Duration.between(query.range.start, query.range.end))
            assertEquals(3, model.open().lines())
            assertEquals(LOGS_NOW, model.open().ranAt)
        }

    @Test
    fun `the screen of the navigation waits for a query`() =
        runTest {
            val model = shown()

            assertEquals(emptyList<String>(), environment.sent)
            assertNull(model.open().result.answer)

            model.run()
            assertEquals("The builder is empty", emptyList<String>(), environment.sent)
        }

    @Test
    fun `a query runs with the limit of the user`() =
        runTest {
            environment.settings.save(LogSettings(limit = 100))
            val model = shown(LogSearch(NODE))

            model.change(LogSettings(limit = 2_000))
            runCurrent()
            model.run()
            runCurrent()

            assertEquals(listOf(100, 2_000), environment.source.queries.map { it.limit })
        }

    @Test
    fun `a new limit is also for a screen that was open before it`() =
        runTest {
            val first = shown(LogSearch(NODE))
            val second = shown(LogSearch(NODE))

            second.change(LogSettings(limit = 100))
            runCurrent()
            first.refresh()
            runCurrent()

            assertEquals(
                100,
                environment.source.queries
                    .last()
                    .limit,
            )
        }

    @Test
    fun `a setting that the phone cannot keep stays as it was`() =
        runTest {
            val model = shown()
            environment.settings.error = StackError.StorageFailed

            model.change(LogSettings(isWrapped = false))
            runCurrent()

            assertEquals(KeptNotice.NotKept(StackError.StorageFailed), model.open().kept.notice)
            assertEquals(true, model.open().settings.isWrapped)
        }

    @Test
    fun `the user writes and runs a query, and the history keeps it`() =
        runTest {
            val model = shown()
            model.drafts.switchTo(LogDraft.Mode.CODE)
            model.drafts.type("$NODE | json")
            runCurrent()
            assertEquals("Only the button runs a query", emptyList<String>(), environment.sent)

            model.run()
            runCurrent()

            assertEquals(5, model.open().lines())
            val entry = log().past.single()
            assertEquals(
                listOf(QueryLanguage.LOGQL, "$NODE | json", LOGS_NOW),
                listOf(entry.language, entry.expression, entry.ranAt),
            )
        }

    @Test
    fun `a pull loads the visible query again, and a history that the user deleted stays empty`() =
        runTest {
            val model = shown(LogSearch(NODE))
            model.drafts.switchTo(LogDraft.Mode.CODE)
            model.drafts.type("{job=")
            environment.logs.update(LOGS_PROFILE.id) { QueryLog() }

            model.refresh()
            runCurrent()

            assertEquals(listOf(NODE, NODE), environment.sent)
            assertEquals("{job=", model.open().draft.expression)
            assertEquals(emptyList<QueryLog.Past>(), log().past)
        }

    @Test
    fun `another period runs the query again, but not a new text`() =
        runTest {
            val model = shown(LogSearch(NODE))
            environment.logs.forgetHistory(LOGS_PROFILE.id)
            model.show(TimeWindow(from = "now-2m", to = "now"))
            runCurrent()
            assertEquals(2, model.open().lines())
            assertEquals("The query that the user deleted does not come back", emptyList<QueryLog.Past>(), log().past)

            model.drafts.build(BuilderQuery(listOf(LabelMatcher(name = "job", value = "other"))))
            model.show(TimeWindow(from = "now-6h", to = "now"))
            runCurrent()

            assertEquals(listOf(NODE, NODE), environment.sent)
        }

    @Test
    fun `a filter changes the query of the visible lines and runs it`() =
        runTest {
            val model = shown(LogSearch(NODE))
            model.drafts.build(BuilderQuery())

            model
                .filter(
                    LineFilterRequest(label = "level", value = "info", place = FilterPlace.SELECTOR, isWanted = true),
                )
            runCurrent()

            assertEquals("""{job="node", level="info"}""", environment.sent.last())
            assertEquals(LogDraft.Mode.BUILDER, model.open().draft.mode)
            model
                .filter(
                    LineFilterRequest(
                        label = "request_id",
                        value = "req-1",
                        place = FilterPlace.PIPELINE,
                        isWanted = false,
                    ),
                )
            runCurrent()
            assertEquals("""{job="node", level="info"} | request_id!="req-1"""", environment.sent.last())
            assertEquals(environment.sent.last(), model.drafts.expression)
        }

    @Test
    fun `a filter that leaves nothing for Loki does not run`() =
        runTest {
            val model = shown(LogSearch(NODE))

            model
                .filter(
                    LineFilterRequest(label = "job", value = "node", place = FilterPlace.SELECTOR, isWanted = false),
                )
            runCurrent()

            assertEquals(1, environment.sent.size)
            assertEquals("""{job!="node"}""", model.open().draft.expression)
        }

    @Test
    fun `an error keeps the lines, and the next run removes it`() =
        runTest {
            val model = shown(LogSearch(NODE))
            val error = StackError.QueryFailed("parse error")
            environment.source.failure = error
            model.run()
            runCurrent()
            assertEquals(error to 5, model.open().run { result.problem to lines() })

            environment.source.failure = null
            model.run()
            runCurrent()
            assertNull(model.open().result.problem)
        }

    @Test
    fun `older lines follow with the limit of the run`() =
        runTest {
            environment.settings.save(LogSettings(limit = 2))
            val model = shown(LogSearch(NODE))
            assertEquals(2, model.open().lines())

            model.loadOlder()
            runCurrent()

            assertEquals(4, model.open().lines())
        }

    @Test
    fun `after a stop, a pull loads the lines that are still visible`() =
        runTest {
            val model = shown(LogSearch(NODE))
            model.drafts.build(BuilderQuery(listOf(LabelMatcher(name = "job", value = "other"))))
            model.run()
            model.stop()
            assertEquals(false, model.open().result.isRunning)

            model.refresh()
            runCurrent()

            assertEquals(NODE, environment.sent.last())
        }

    @Test
    fun `without a profile or without Loki there is nothing to read`() =
        runTest {
            environment.profiles.delete(LOGS_PROFILE.id)
            val model = shown(LogSearch(NODE))
            assertEquals(LogsState.NoProfile, model.state.value)

            environment.profiles.save(LOGS_PROFILE.copy(lokiUid = null))
            runCurrent()
            assertEquals(LogsState.NoSource, model.state.value)
            assertEquals(emptyList<String>(), environment.sent)
        }

    @Test
    fun `the query of the link runs when the profile gets a data source`() =
        runTest {
            environment.profiles.save(LOGS_PROFILE.copy(lokiUid = null))
            val model = shown(LogSearch(NODE))

            environment.profiles.save(LOGS_PROFILE)
            runCurrent()

            assertEquals(5, model.open().lines())
        }

    @Test
    fun `an edit of the profile keeps the data source of the link`() =
        runTest {
            val model = shown(LogSearch(NODE, source = "panel"))

            environment.profiles.save(LOGS_PROFILE.copy(name = "House"))
            runCurrent()
            model.run()
            runCurrent()

            assertEquals(listOf("panel", "panel"), environment.source.queries.map { it.source })
        }

    @Test
    fun `another profile removes the lines and gets no query`() =
        runTest {
            val model = shown(LogSearch(NODE, source = "panel"))
            assertEquals(
                "panel",
                environment.source.queries
                    .single()
                    .source,
            )

            environment.activateWork()
            runCurrent()
            model.run()
            model.save("Mine")
            runCurrent()

            assertEquals(LogsState.NoProfile, model.state.value)
            assertEquals(1, environment.source.queries.size)
            assertEquals(QueryLog(), environment.logs.log(ProfileId("work")).first())
        }

    @Test
    fun `the end of the process keeps the query and runs it again`() =
        runTest {
            val saved = SavedStateHandle()
            val before = shown(LogSearch(NODE), saved)
            before.drafts.switchTo(LogDraft.Mode.CODE)
            before.drafts.type("$NODE |= \"disk\"")

            val after = shown(LogSearch(NODE), saved)

            assertEquals(listOf(NODE, NODE), environment.sent)
            assertEquals("$NODE |= \"disk\"" to LogDraft.Mode.CODE, after.open().draft.run { expression to mode })
            assertEquals(1, log().past.size)
        }

    @Test
    fun `a query is saved with a name in the language of Loki`() =
        runTest {
            val model = shown(LogSearch(NODE))

            model.save(" Node ")
            runCurrent()

            assertEquals(setOf("Node"), model.open().kept.savedNames)
            assertEquals(KeptNotice.Saved("Node"), model.open().kept.notice)
            assertEquals(QueryLanguage.LOGQL, log().saved.single().language)
            model.forgetNotice()
            runCurrent()
            assertNull(model.open().kept.notice)
        }

    @Test
    fun `the labels and their values come from Loki`() =
        runTest {
            val model = shown()

            model.askLabels(label = null, others = emptyList())
            runCurrent()
            assertEquals(listOf("job", "level"), model.open().choices.entries)

            model.askLabels(label = "level", others = emptyList())
            runCurrent()
            assertEquals("level" to listOf("info"), model.open().choices.run { label to entries })
        }

    private suspend fun log(): QueryLog = environment.logs.log(LOGS_PROFILE.id).first()

    private fun LogsViewModel.open() = state.value as LogsState.Open

    private fun LogsState.Open.lines(): Int? = result.answer?.run { lines.size }

    private fun TestScope.shown(
        search: LogSearch? = null,
        saved: SavedStateHandle = SavedStateHandle(),
    ): LogsViewModel {
        val model = environment.open(search, saved)
        backgroundScope.launch { model.state.collect {} }
        runCurrent()
        return model
    }
}
