package org.dr460nf1r3.dragoneye.feature.alerts.action

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.alerts.AlertBench
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.alerts.WORK
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListViewModel
import org.dr460nf1r3.dragoneye.feature.alerts.settle
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** One alert, while another one has all of its labels and one more. */
class SingleAlertTest {
    @get:Rule
    val main = MainDispatcher()

    private val web = alert()
    private val wider = web.copy(fingerprint = Fingerprint("wider"), labels = web.labels + ("zone" to "a"))
    private val bench = AlertBench(web, wider)

    @Test
    fun `an acknowledgement leaves out the other alert, and the undo ends it`() =
        runTest {
            val viewModel = open()
            viewModel.start(AlertAction.Acknowledge(listOf(web)))

            assertEquals(listOf(web), bench.source.alerts.filter(saved()::matches))
            assertEquals(1, viewModel.noticeOf<ActionNotice.Done>().alerts)
            val silence = bench.silences.silences.single()
            assertTrue(silence.isAcknowledgement)

            viewModel.takeBack()
            assertEquals(ActionNotice.Undone, viewModel.notice)
            assertEquals(listOf(SilenceState.EXPIRED), bench.silences.silences.map { it.state })
        }

    @Test
    fun `the sheet has the number and the label of what the silence then leaves out`() =
        runTest {
            val viewModel = open()
            viewModel.handle(ActionEvent.ChooseSilence(PROFILE.id, listOf(web)))
            settle()
            val choice = checkNotNull(viewModel.actions.value.choice as? SilenceChoice.Shared)
            assertEquals(1 to listOf("zone"), choice.matched to choice.leftOut)
            assertEquals(web.labels, choice.labels)

            viewModel.handle(choice.start(SilenceEnd.After(SilencePeriod.ONE_HOUR), "New disk"))
            settle()
            assertEquals(listOf(web), bench.source.alerts.filter(saved()::matches))
        }

    @Test
    fun `an alert that started after the last refresh is left out too`() =
        runTest {
            bench.source.alerts -= wider
            val viewModel = open()
            bench.source.alerts += wider

            viewModel.start(AlertAction.Acknowledge(listOf(web)))

            assertEquals(listOf(web), bench.source.alerts.filter(saved()::matches))
        }

    @Test
    fun `without a list from the server nothing is saved, and the next try compares`() =
        runTest {
            val viewModel = open()
            bench.source.error = StackError.Unreachable
            viewModel.start(AlertAction.Acknowledge(listOf(web)))

            val failed = viewModel.noticeOf<ActionNotice.Failed>()
            assertEquals(StackError.Unreachable, failed.error)
            assertEquals(emptyList<SilenceDraft>(), bench.silences.saved)

            bench.source.error = null
            viewModel.handle(ActionEvent.Retry(failed.attempt))
            settle()
            assertEquals(listOf(web), bench.source.alerts.filter(saved()::matches))
        }

    @Test
    fun `an alert with the same labels is in the number of the sheet and of the message`() =
        runTest {
            bench.source.alerts += web.copy(fingerprint = Fingerprint("twin"))
            val viewModel = open()
            viewModel.handle(ActionEvent.ChooseSilence(PROFILE.id, listOf(web)))
            settle()
            assertEquals(
                2,
                viewModel.actions.value.choice
                    ?.matched,
            )

            viewModel.start(AlertAction.Acknowledge(listOf(web)))
            assertEquals(2, viewModel.noticeOf<ActionNotice.Done>().alerts)
        }

    @Test
    fun `an extension and its undo keep what the acknowledgement leaves out`() =
        runTest {
            val viewModel = open()
            viewModel.start(AlertAction.Acknowledge(listOf(web)))
            val first = bench.silences.silences.single()
            assertTrue(LabelMatcher(name = "zone", value = "") in first.matchers)

            viewModel.start(AlertAction.Extend(first, SilencePeriod.ONE_HOUR))
            val longer = first.copy(end = first.end + SilencePeriod.ONE_HOUR.duration)
            assertEquals(listOf(longer), bench.silences.silences)
            viewModel.takeBack()

            assertEquals(listOf(first), bench.silences.silences)
        }

    @Test
    fun `in the list with all profiles only the alerts of the own profile count`() =
        runTest {
            val all = AlertBench(web, others = listOf(WORK))
            all.sessions.setState(WORK.id, SIGNED_IN)
            val work = all.serverOf(WORK)
            work.source.alerts += listOf(web, wider)
            val viewModel = open(all)

            listOf(PROFILE, WORK).forEach { viewModel.start(AlertAction.Acknowledge(listOf(web)), it.id) }

            val zone = LabelMatcher(name = "zone", value = "")
            val saved = listOf(all.silences, work.silences).map { it.saved.single() }
            assertEquals(listOf(false, true), saved.map { zone in it.matchers })
        }

    private fun saved(): SilenceDraft = bench.silences.saved.single()

    private fun TestScope.open(bench: AlertBench = this@SingleAlertTest.bench) = bench.list().also { show(it.state) }

    context(scope: TestScope)
    private fun AlertListViewModel.start(
        action: AlertAction,
        profile: ProfileId = PROFILE.id,
    ) {
        handle(ActionEvent.Start(profile, action))
        scope.settle()
    }

    context(scope: TestScope)
    private fun AlertListViewModel.takeBack() {
        handle(ActionEvent.TakeBack(checkNotNull(notice)))
        scope.settle()
    }
}
