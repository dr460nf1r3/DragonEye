package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_PROFILE
import org.dr460nf1r3.dragoneye.feature.logs.LogsEnvironment
import org.dr460nf1r3.dragoneye.feature.logs.NODE
import org.dr460nf1r3.dragoneye.feature.logs.navigation.RelatedSearch
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private val WINDOW = TimeWindow(from = "now-6h", to = "now")

/** A link that has labels and no query. */
class RelatedLinkTest {
    @get:Rule
    val main = MainDispatcher()

    private val environment = LogsEnvironment()

    @Test
    fun `the labels that Loki has become the query, which runs at once`() =
        runTest {
            val model = shown("job" to "node", "mode" to "idle")

            val state = model.state.value as LogsState.Open
            assertEquals(NODE to WINDOW, state.draft.run { expression to window })
            assertEquals(listOf(NODE), environment.sent)
            assertEquals(5, state.result.answer?.run { lines.size })
            val past =
                environment.logs
                    .log(LOGS_PROFILE.id)
                    .first()
                    .past
            assertEquals(listOf(NODE), past.map { it.expression })
        }

    @Test
    fun `no common label is a state with the names, and the user can go on to the builder`() =
        runTest {
            val saved = SavedStateHandle()
            val model = shown("pod" to "web", "mode" to "idle", saved = saved)
            assertEquals(LogsState.NoLabels(listOf("pod", "mode")), model.state.value)

            model.linked.skip()
            runCurrent()
            assertEquals("" to WINDOW, (model.state.value as LogsState.Open).draft.run { expression to window })

            val after = shown("pod" to "web", saved = saved)
            assertEquals("", (after.state.value as LogsState.Open).draft.expression)
            assertEquals(emptyList<String>(), environment.sent)
        }

    @Test
    fun `an error of Loki is not a missing label, and the user can try again`() =
        runTest {
            environment.source.failure = StackError.Unreachable
            val model = shown("job" to "node")
            assertEquals(LogsState.Failed(StackError.Unreachable), model.state.value)

            environment.source.failure = null
            model.solveLink()
            runCurrent()

            assertEquals(listOf(NODE), environment.sent)
        }

    @Test
    fun `the end of the process keeps the query of the user`() =
        runTest {
            val saved = SavedStateHandle()
            shown("job" to "node", saved = saved).drafts.type("{level=\"info\"}")

            val after = shown("job" to "node", saved = saved)

            assertEquals("{level=\"info\"}", (after.state.value as LogsState.Open).draft.expression)
            assertEquals("The last run is repeated", listOf(NODE, NODE), environment.sent)
        }

    @Test
    fun `a data source that the profile gets later solves the link`() =
        runTest {
            environment.profiles.save(LOGS_PROFILE.copy(lokiUid = null))
            val model = shown("job" to "node")
            assertEquals(LogsState.NoSource, model.state.value)

            environment.profiles.save(LOGS_PROFILE)
            runCurrent()

            assertEquals(listOf("loki" to NODE), environment.source.queries.map { it.source to it.expression })
        }

    @Test
    fun `a link that found no data source, no label or no server asks nothing of another profile`() =
        runTest {
            environment.profiles.save(LOGS_PROFILE.copy(lokiUid = null))
            val withoutSource = shown("job" to "node")
            environment.profiles.save(LOGS_PROFILE)
            val withoutLabel = shown("pod" to "web")
            environment.source.failure = StackError.Unreachable
            val failed = shown("job" to "node")
            environment.source.failure = null
            val before = environment.source.asked

            environment.activateWork()
            runCurrent()
            listOf(withoutSource, withoutLabel, failed).forEach(LogsViewModel::solveLink)
            runCurrent()

            assertEquals(before, environment.source.asked)
        }

    private fun TestScope.shown(
        vararg labels: Pair<String, String>,
        saved: SavedStateHandle = SavedStateHandle(),
    ): LogsViewModel {
        val matchers = labels.map { (name, value) -> LabelMatcher(name = name, value = value) }
        val model = environment.open(RelatedSearch(matchers, WINDOW), saved)
        backgroundScope.launch { model.state.collect {} }
        runCurrent()
        return model
    }
}
