package org.dr460nf1r3.dragoneye.feature.alerts.detail

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.alerts.AlertBench
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.groups
import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListState
import org.dr460nf1r3.dragoneye.feature.alerts.occurrence
import org.dr460nf1r3.dragoneye.feature.alerts.settle
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.dr460nf1r3.dragoneye.feature.alerts.silence
import org.dr460nf1r3.dragoneye.feature.alerts.silencedBy
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.Duration

class AlertDetailViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val alert = alert().silencedBy(silence())
    private val bench = AlertBench(alert, profile = PROFILE.copy(relayUrl = "https://relay.example.org"))
    private val yesterday = NOW - Duration.ofDays(1)

    @Test
    fun `shows the silences of the alert and not the other ones`() =
        runTest {
            bench.silences.silences += silence()
            bench.silences.silences += silence().copy(id = SilenceId("other"))

            assertEquals(listOf(silence()), open().content().silences)
        }

    @Test
    fun `the earlier occurrences do not have the alert itself`() =
        runTest {
            val earlier = occurrence(startedAt = yesterday, resolvedAt = yesterday + Duration.ofMinutes(5))
            serve(occurrence(startedAt = alert.startedAt, resolvedAt = null), earlier)

            assertEquals(Occurrences.Found(listOf(earlier)), open().content().occurrences)
            assertEquals(listOf(alert.fingerprint), bench.history.queries.map { it.fingerprint })
        }

    @Test
    fun `an alert that ended keeps its history`() =
        runTest {
            val last = occurrence(startedAt = yesterday, resolvedAt = NOW)
            serve(last)
            bench.source.alerts.clear()
            val content = open().content()

            assertNull(content.alert)
            assertEquals(Occurrences.Found(listOf(last)), content.occurrences)
        }

    @Test
    fun `an error of the relay does not hide the alert`() =
        runTest {
            bench.history.answer = { Outcome.Failure(StackError.Unreachable) }
            val content = open().content()

            assertEquals(alert, content.alert)
            assertEquals(Occurrences.Failed(StackError.Unreachable), content.occurrences)
        }

    @Test
    fun `without a relay the app does not ask for the history`() =
        runTest {
            val bench = AlertBench(alert)
            val viewModel = bench.detail(alert).also { show(it.state) }

            assertEquals(Occurrences.Unavailable, viewModel.content().occurrences)
            assertEquals(0, bench.history.queries.size)
        }

    @Test
    fun `an action in the detail loads the list next to it again`() =
        runTest {
            val list = bench.list().also { show(it.state) }
            val detail = open()
            bench.source.alerts.clear()
            detail.handle(ActionEvent.Start(PROFILE.id, AlertAction.Acknowledge(listOf(alert))))
            settle()

            assertEquals(0, (list.state.value as AlertListState.Content).groups.size)
        }

    private fun serve(vararg occurrences: AlertOccurrence) {
        bench.history.answer = { Outcome.Success(HistoryPage(occurrences.toList(), next = null)) }
    }

    private fun TestScope.open() = bench.detail(alert).also { show(it.state) }

    private fun AlertDetailViewModel.content() = state.value as AlertDetailState.Content
}
