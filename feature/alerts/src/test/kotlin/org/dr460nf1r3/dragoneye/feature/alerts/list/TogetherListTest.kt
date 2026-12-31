package org.dr460nf1r3.dragoneye.feature.alerts.list

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertFilter
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.SilenceRules
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.alerts.AlertBench
import org.dr460nf1r3.dragoneye.feature.alerts.CLUB
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.alerts.WORK
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionNotice
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.settle
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Duration

private val WORK_USER = SessionState.SignedIn(UserIdentity(login = "kim", displayName = "Kim", email = null))

/** The alert list of all profiles. Both Alertmanagers have an alert with the same labels. */
class TogetherListTest {
    @get:Rule
    val main = MainDispatcher()

    private val strictWork =
        WORK.copy(silenceRules = SilenceRules(acknowledgementMinutes = 5, confirmationLimit = 1))
    private val bench = AlertBench(alert(), others = listOf(strictWork, CLUB))
    private val work = bench.serverOf(strictWork)
    private val club = bench.serverOf(CLUB)

    @Before
    fun fireAtWork() {
        work.source.alerts += alert()
        bench.sessions.setState(WORK.id, WORK_USER)
        bench.sessions.setState(CLUB.id, SIGNED_IN)
    }

    @Test
    fun `each profile has its own alerts, and the tiles count all of them`() =
        runTest {
            val content = open().content()

            assertEquals(listOf("Home", "Work", "Club"), content.parts.map { it.profile.name })
            assertEquals(listOf(1, 1, 0), content.parts.map { it.groups.size })
            assertEquals(mapOf(AlertSeverity.CRITICAL to 2), content.summary)
        }

    @Test
    fun `a failure of one profile hides no other one`() =
        runTest {
            work.source.error = StackError.Unreachable
            club.source.error = StackError.SignedOut

            val content = open().content()

            assertEquals(1, content.partOf(PROFILE).groups.size)
            assertEquals(AlertFeed.State.Failed(StackError.Unreachable), content.partOf(WORK).state)
            assertEquals(AlertFeed.State.Failed(StackError.SignedOut), content.partOf(CLUB).state)
            assertEquals("a missing answer is no good news", false, content.isComplete)
        }

    @Test
    fun `a profile without an Alertmanager says so and asks nobody`() =
        runTest {
            bench.profiles.save(CLUB.copy(alertmanagerUid = null))
            club.source.error = StackError.Unreachable

            val content = open().content()

            assertEquals(AlertFeed.State.NoAlertmanager, content.partOf(CLUB).state)
            assertEquals(true, content.isComplete)
        }

    @Test
    fun `an action and its undo go only to the server of the alert, with its user and its rules`() =
        runTest {
            val viewModel = open()

            viewModel.handle(ActionEvent.Start(WORK.id, AlertAction.Acknowledge(listOf(alert()))))
            settle()

            val draft = work.silences.saved.single()
            assertEquals("Kim", draft.creator)
            assertEquals(NOW + Duration.ofMinutes(5), draft.end)

            viewModel.handle(ActionEvent.TakeBack(checkNotNull(viewModel.actions.value.notice)))
            settle()
            assertEquals(
                SilenceState.EXPIRED,
                work.silences.silences
                    .single()
                    .state,
            )
            assertEquals("the same alert of the other profile", 0, bench.silences.saved.size)
        }

    @Test
    fun `the number for the confirmation is the one of the profile`() =
        runTest {
            val two = listOf(alert(instance = "web-1"), alert(instance = "web-2"))
            listOf(bench.source, work.source).forEach { source ->
                source.alerts.clear()
                source.alerts += two
            }
            val viewModel = open()

            viewModel.handle(ActionEvent.Start(PROFILE.id, AlertAction.Acknowledge(two)))
            settle()
            assertNull(viewModel.actions.value.question)

            viewModel.handle(ActionEvent.Start(WORK.id, AlertAction.Acknowledge(two)))
            settle()
            assertEquals(2, checkNotNull(viewModel.actions.value.question).submission.alerts)
            assertEquals(0, work.silences.saved.size)
        }

    @Test
    fun `no action goes to a server with another user`() =
        runTest {
            val viewModel = open()
            bench.sessions.setState(WORK.id, SIGNED_IN)

            viewModel.handle(ActionEvent.Start(WORK.id, AlertAction.Acknowledge(listOf(alert()))))
            settle()

            assertEquals(0, work.silences.saved.size)
            assertEquals(listOf("Home", "Club"), viewModel.content().parts.map { it.profile.name })
        }

    @Test
    fun `another active profile changes nothing in the list`() =
        runTest {
            val viewModel = open()
            val before = viewModel.content()

            bench.profiles.activate(WORK.id)
            settle()

            assertEquals(before, viewModel.content())
        }

    @Test
    fun `a list of a link shows only the active profile`() =
        runTest {
            val matcher = LabelMatcher(name = "alertname", value = "InstanceDown")
            val viewModel = bench.list(filter = AlertFilter(matchers = listOf(matcher))).also { show(it.state) }

            assertEquals(listOf(PROFILE), viewModel.content().parts.map { it.profile })
            assertEquals(false, viewModel.content().isTogether)
        }

    @Test
    fun `the assistant of the active profile gets nothing about the alerts of the others`() =
        runTest {
            assertNull(open().content().shown())
        }

    @Test
    fun `an error names the profile that must sign in`() =
        runTest {
            val viewModel = open()
            work.silences.error = StackError.SignedOut

            viewModel.handle(ActionEvent.Start(WORK.id, AlertAction.Acknowledge(listOf(alert()))))
            settle()

            val failed = viewModel.actions.value.notice
            assertEquals(WORK.id, (failed as? ActionNotice.Failed)?.run { attempt.profile.id })
        }

    private fun TestScope.open() = bench.list().also { show(it.state) }

    private fun AlertListViewModel.content() = state.value as AlertListState.Content

    private fun AlertListState.Content.partOf(profile: Profile) = parts.single { it.profile.id == profile.id }
}
