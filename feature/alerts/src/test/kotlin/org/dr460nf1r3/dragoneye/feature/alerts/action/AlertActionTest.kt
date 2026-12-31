package org.dr460nf1r3.dragoneye.feature.alerts.action

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.feature.alerts.AlertBench
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListState
import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListViewModel
import org.dr460nf1r3.dragoneye.feature.alerts.settle
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.dr460nf1r3.dragoneye.feature.alerts.silence
import org.dr460nf1r3.dragoneye.feature.alerts.silencedBy
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.startSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

class AlertActionTest {
    @get:Rule
    val main = MainDispatcher()

    private val web = List(2) { alert(instance = "web-$it") }
    private val bench =
        AlertBench(web[0], web[1], alert(instance = "db-1"), alert(name = "Other", severity = null))

    private val AlertListViewModel.notice: ActionNotice?
        get() = actions.value.notice

    private inline fun <reified T : ActionNotice> AlertListViewModel.noticeOf(): T = checkNotNull(notice as? T)

    @Test
    fun `an acknowledgement of a group has the shared labels, the user and an undo`() =
        runTest {
            val viewModel = open()
            start(viewModel, AlertAction.Acknowledge(web))

            val draft = bench.silences.saved.single()
            assertEquals(setOf("alertname", "job", "severity"), draft.matchers.map(LabelMatcher::name).toSet())
            assertEquals("Nico", draft.creator)
            assertTrue(draft.comment, draft.comment.startsWith("ACK!"))
            val done = viewModel.noticeOf<ActionNotice.Done>()
            assertEquals("also matches db-1", 3, done.alerts)
            assertEquals(NOW + Duration.ofMinutes(30), done.end)

            viewModel.handle(ActionEvent.TakeBack(done))
            settle()
            assertEquals(ActionNotice.Undone, viewModel.notice)
            assertEquals(
                SilenceState.EXPIRED,
                bench.silences.silences
                    .single()
                    .state,
            )
        }

    @Test
    fun `the list shows the new state at once`() =
        runTest {
            val viewModel = open()
            bench.source.alerts.replaceAll { it.silencedBy(silence()) }
            start(viewModel, AlertAction.Acknowledge(web))

            assertEquals(emptyMap<Any, Int>(), (viewModel.state.value as AlertListState.Content).summary)
        }

    @Test
    fun `a viewer gets the message of the server and can try again`() =
        runTest {
            val viewModel = open()
            val failed = refused(viewModel)
            assertEquals(StackError.Forbidden("Viewer"), failed.error)

            bench.silences.error = null
            viewModel.handle(ActionEvent.Retry(failed.attempt))
            settle()
            assertTrue(viewModel.notice is ActionNotice.Done)
        }

    @Test
    fun `an attempt never goes to another user of the profile`() =
        runTest {
            bench.sessions.startSession(PROFILE.id, "dragon")
            val viewModel = open()
            val failed = refused(viewModel)

            bench.silences.error = null
            bench.sessions.startSession(PROFILE.id, "kim")
            viewModel.handle(ActionEvent.Retry(failed.attempt))
            settle()

            assertEquals(AlertListState.NoProfile, viewModel.state.value)
            assertEquals(emptyList<SilenceDraft>(), bench.silences.saved)
        }

    @Test
    fun `without a login nothing is saved`() =
        runTest {
            val viewModel = open()
            bench.sessions.setState(PROFILE.id, SessionState.SignedOut)
            start(viewModel, AlertAction.Acknowledge(web))

            assertEquals(StackError.SignedOut, viewModel.noticeOf<ActionNotice.Failed>().error)
            assertEquals(emptyList<SilenceDraft>(), bench.silences.saved)
        }

    @Test
    fun `a silence for more than ten alerts waits for the user`() =
        runTest {
            val many = fireMoreThanTheLimit()
            val viewModel = open()
            val question = ask(viewModel, many)
            assertEquals(11, question.submission.alerts)

            viewModel.handle(ActionEvent.Cancel)
            settle()
            assertNull(viewModel.actions.value.question)
            assertEquals(emptyList<SilenceDraft>(), bench.silences.saved)

            viewModel.handle(ActionEvent.Confirm(question.attempt))
            settle()
            assertEquals(11, viewModel.noticeOf<ActionNotice.Done>().alerts)
            assertEquals("the app lock is off", 0, bench.unlock.requests)
        }

    @Test
    fun `with the app lock on, a refused unlock saves nothing and asks again with the reason`() =
        runTest {
            bench.appLock.enabled.value = true
            bench.unlock.result = UnlockResult.Dismissed
            val many = fireMoreThanTheLimit()
            val viewModel = open()
            val question = ask(viewModel, many)
            assertNull(question.submission.refusal)

            viewModel.handle(ActionEvent.Confirm(question.attempt))
            settle()
            assertEquals(
                question.copy(submission = question.submission.copy(refusal = UnlockResult.Dismissed)),
                viewModel.actions.value.question,
            )
            assertEquals(emptyList<SilenceDraft>(), bench.silences.saved)

            bench.unlock.result = UnlockResult.Unlocked
            viewModel.handle(ActionEvent.Confirm(question.attempt))
            settle()
            assertEquals(11, viewModel.noticeOf<ActionNotice.Done>().alerts)
        }

    @Test
    fun `with the app lock on, an acknowledgement of few alerts needs no unlock`() =
        runTest {
            bench.appLock.enabled.value = true
            val viewModel = open()
            start(viewModel, AlertAction.Acknowledge(web))

            assertEquals(1 to 0, bench.silences.saved.size to bench.unlock.requests)
        }

    @Test
    fun `a group without a common label gives no silence`() =
        runTest {
            val strangers = listOf(web[0], web[1].copy(labels = mapOf("alertname" to "Else")))
            val viewModel = open()
            val events =
                listOf(
                    ActionEvent.Start(PROFILE.id, AlertAction.Acknowledge(strangers)),
                    ActionEvent.ChooseSilence(PROFILE.id, strangers),
                )
            events.forEach { event ->
                viewModel.handle(event)
                settle()
                assertEquals(ActionNotice.Refused(ActionNotice.Reason.NO_COMMON_LABEL), viewModel.notice)
                viewModel.handle(ActionEvent.Shown(checkNotNull(viewModel.notice)))
                settle()
                assertNull(viewModel.notice)
            }
            assertEquals(emptyList<SilenceDraft>(), bench.silences.saved)
        }

    @Test
    fun `the sheet knows what the silence matches, and the silence has the end and the comment of the user`() =
        runTest {
            val viewModel = open()
            viewModel.handle(ActionEvent.ChooseSilence(PROFILE.id, web))
            settle()
            val choice = checkNotNull(viewModel.actions.value.choice)
            assertEquals(mapOf("alertname" to "InstanceDown", "job" to "node", "severity" to "critical"), choice.labels)
            assertEquals(3, choice.matched)

            start(viewModel, silenceUntil(SilenceEnd.After(SilencePeriod.FOUR_HOURS)))
            assertNull(viewModel.actions.value.choice)
            assertEquals(
                NOW + Duration.ofHours(4),
                bench.silences.saved
                    .single()
                    .end,
            )
            assertEquals(
                "New disk",
                bench.silences.saved
                    .single()
                    .comment,
            )
        }

    @Test
    fun `an end that passed while the sheet was open is refused`() =
        runTest {
            val viewModel = open()
            start(viewModel, silenceUntil(SilenceEnd.At(NOW)))

            assertEquals(ActionNotice.Refused(ActionNotice.Reason.ENDS_TOO_EARLY), viewModel.notice)
            assertEquals(emptyList<SilenceDraft>(), bench.silences.saved)
        }

    @Test
    fun `the undo of an extension restores the end and keeps the silence`() =
        runTest {
            bench.silences.silences += silence()
            val viewModel = open()
            start(viewModel, AlertAction.Extend(silence(), SilencePeriod.ONE_HOUR))
            assertEquals(silence().end + Duration.ofHours(1), stored().single().first)

            takeBack(viewModel)
            assertEquals(listOf(silence().end to SilenceState.ACTIVE), stored())
        }

    @Test
    fun `the undo of an ended silence makes it again`() =
        runTest {
            bench.silences.silences += silence()
            val viewModel = open()
            start(viewModel, AlertAction.EndSilence(silence()))
            assertEquals(listOf(silence().end to SilenceState.EXPIRED), stored())

            takeBack(viewModel)
            assertEquals(listOf(silence().end to SilenceState.EXPIRED, silence().end to SilenceState.ACTIVE), stored())
        }

    @Test
    fun `a failed undo says so and can run again`() =
        runTest {
            val viewModel = open()
            start(viewModel, AlertAction.Acknowledge(web))
            bench.silences.error = StackError.Unreachable
            takeBack(viewModel)
            assertEquals(StackError.Unreachable, viewModel.noticeOf<ActionNotice.UndoFailed>().error)

            bench.silences.error = null
            takeBack(viewModel)
            assertEquals(ActionNotice.Undone, viewModel.notice)
        }

    @Test
    fun `after a lost answer the list shows what the server has`() =
        runTest {
            bench.silences.silences += silence()
            bench.source.alerts[0] = web[0].silencedBy(silence())
            val viewModel = open()
            assertEquals(SilenceState.ACTIVE, viewModel.shownSilence())
            bench.silences.areAnswersLost = true

            start(viewModel, AlertAction.EndSilence(silence()))

            assertEquals(StackError.AnswerLost, viewModel.noticeOf<ActionNotice.Failed>().error)
            assertEquals(SilenceState.EXPIRED, viewModel.shownSilence())
        }

    @Test
    fun `a second undo after a lost answer makes no second silence`() =
        runTest {
            bench.silences.silences += silence()
            val viewModel = open()
            start(viewModel, AlertAction.EndSilence(silence()))
            bench.silences.areAnswersLost = true
            takeBack(viewModel)
            assertEquals(StackError.AnswerLost, viewModel.noticeOf<ActionNotice.UndoFailed>().error)

            bench.silences.areAnswersLost = false
            takeBack(viewModel)

            assertEquals(1, stored().count { it.second == SilenceState.ACTIVE })
        }

    @Test
    fun `a second tap on a slow connection does not make a second silence`() =
        runTest {
            val viewModel = open(SlowSilences(bench.silences))
            repeat(2) { start(viewModel, AlertAction.Acknowledge(web)) }
            assertTrue(viewModel.actions.value.isRunning(PROFILE.id, web[0]))
            settle(3.seconds)

            assertEquals(1, bench.silences.saved.size)
            assertTrue(!viewModel.actions.value.isRunning(PROFILE.id, web[0]))
        }

    @Test
    fun `an action continues after the user leaves the screen`() =
        runTest {
            val viewModel = open(SlowSilences(bench.silences))
            start(viewModel, AlertAction.Acknowledge(web))
            viewModel.viewModelScope.cancel()
            settle(3.seconds)

            assertEquals(1, bench.silences.saved.size)
        }

    private fun AlertListViewModel.shownSilence(): SilenceState? =
        (state.value as AlertListState.Content)
            .loaded
            .single()
            .silences
            .values
            .singleOrNull()
            ?.state

    private fun TestScope.open(silences: SilenceControl = bench.silences) =
        bench.list(silences = silences).also { show(it.state) }

    private fun TestScope.start(
        viewModel: AlertListViewModel,
        action: AlertAction,
    ) {
        viewModel.handle(ActionEvent.Start(PROFILE.id, action))
        settle()
    }

    private fun fireMoreThanTheLimit(): List<Alert> =
        List(11) { alert(instance = "node-$it") }.also { alerts ->
            bench.source.alerts.clear()
            bench.source.alerts += alerts
        }

    private fun TestScope.ask(
        viewModel: AlertListViewModel,
        alerts: List<Alert>,
    ): ActionState.Question {
        start(viewModel, AlertAction.Acknowledge(alerts))
        return checkNotNull(viewModel.actions.value.question)
    }

    private fun TestScope.takeBack(viewModel: AlertListViewModel) {
        viewModel.handle(ActionEvent.TakeBack(checkNotNull(viewModel.notice)))
        settle()
    }

    private fun silenceUntil(end: SilenceEnd) = AlertAction.SilenceAlerts(alerts = web, end = end, comment = "New disk")

    private fun TestScope.refused(viewModel: AlertListViewModel): ActionNotice.Failed {
        bench.silences.error = StackError.Forbidden("Viewer")
        start(viewModel, AlertAction.Acknowledge(web))
        return viewModel.noticeOf()
    }

    private fun stored(): List<Pair<Instant, SilenceState>> = bench.silences.silences.map { it.end to it.state }

    private class SlowSilences(
        private val silences: SilenceControl,
    ) : SilenceControl by silences {
        override suspend fun save(
            profile: Profile,
            draft: SilenceDraft,
        ): Outcome<SilenceId> {
            delay(2.seconds)
            return silences.save(profile, draft)
        }
    }
}
