package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeInvestigationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import kotlin.coroutines.cancellation.CancellationException

/** What a refresh does with the investigations and their listener. */
@OptIn(ExperimentalCoroutinesApi::class)
class InvestigatedAlertsTest {
    private val source = FakeAlertSource()
    private val display = FakeNotificationDisplay()
    private val store = FakeNotificationStore()
    private val investigations = FakeInvestigationStore()
    private val clock = FakeClock(NOW)
    private val listener = Listener()
    private val disk = alert("Disk")
    private val node = NotificationKey.forLabels(group().labels)
    private val verdict = InvestigationState.Judged(Verdict(Verdict.Advice.STEP_IN, "The disk is full."), at = NOW)
    private var isSignedIn = true
    private val shown =
        ShownNotifications(
            store = store,
            display = display,
            profiles = FakeProfileStore(SAMPLE_PROFILE),
            isSignedIn = { isSignedIn },
        )
    private val notifier =
        AlertNotifier(
            source = source,
            shown = shown,
            clock = clock,
            investigations = investigations,
            listener = listener,
        ) { clock.zone }

    @Test
    fun `the listener hears only of notifications with a new alert, after the user can see them`() =
        runTest {
            source.groups += listOf(group(disk), group(alert("Web"), name = "web"))
            refresh()
            source.groups += group(alert("Load"), name = "load")
            source.groups[1] = group(alert("Web", severity = "info"), name = "web")
            refresh()
            refresh()

            assertEquals(listOf(listOf("Disk", "Web"), listOf("Load")), listener.names)
            assertEquals(listOf(1, 2), listener.plansBefore)
        }

    @Test
    fun `the listener hears of nothing that the user cannot see`() =
        runTest {
            source.groups += group(disk)
            display.isPermitted = false
            refresh()
            display.isPermitted = true
            isSignedIn = false
            refresh()
            isSignedIn = true
            source.error = StackError.Unreachable
            assertEquals(Outcome.Failure(StackError.Unreachable), refresh())

            assertEquals(emptyList<List<String>>(), listener.names)
        }

    /** Another attempt of the refresh would repeat the sound. */
    @Test
    fun `an error of the listener is no error of the refresh and repeats no sound`() =
        runTest {
            source.groups += group(disk)
            listener.work = { error("The queue is broken") }

            assertEquals(Outcome.Success(Unit), refresh())
            assertEquals(Outcome.Success(Unit), refresh())

            assertEquals(listOf(1, 0), display.plans.map { it.show.size })
        }

    @Test
    fun `a stop of the work goes through the listener`() =
        runTest {
            source.groups += group(disk)
            listener.work = { throw CancellationException("stopped") }

            val refresh = launch { refresh() }
            refresh.join()

            assertTrue(refresh.isCancelled)
        }

    @Test
    fun `a slow listener does not hold the next refresh or the end of the session`() =
        runTest {
            source.groups += group(disk)
            val rest = CompletableDeferred<Unit>()
            listener.work = { rest.await() }
            val first = launch { refresh() }
            runCurrent()

            val others = launch { refresh().also { shown.change(SAMPLE_PROFILE) {} } }
            runCurrent()

            assertTrue(others.isCompleted)
            rest.complete(Unit)
            first.join()
        }

    @Test
    fun `a notification that changes keeps its verdict`() =
        runTest {
            source.groups += group(disk)
            refresh()
            investigate(verdict)

            source.groups[0] = group(disk, alert("Web", severity = "info"))
            refresh()

            assertEquals(
                verdict,
                display.plans
                    .last()
                    .show
                    .single()
                    .investigation,
            )
        }

    @Test
    fun `the end of a group removes its investigation and ends its work`() =
        runTest {
            source.groups += group(disk)
            refresh()
            investigate(verdict)

            source.groups.clear()
            refresh()

            assertEquals(emptyMap<NotificationKey, Investigation>(), stored())
            assertEquals(listOf(setOf(node)), listener.gone)
        }

    /** The user who chose another receiver or other matchers does not see the alert any more. */
    @Test
    fun `a group that the user does not want any more has no investigation`() =
        runTest {
            source.groups += group(disk)
            refresh()
            investigate(verdict)

            store.updateState(SAMPLE_PROFILE.id) { it.copy(receivers = setOf("another")) }
            refresh()

            assertEquals(emptyMap<NotificationKey, Investigation>(), stored())
        }

    /** The user can take a silence back, and the notification then shows the verdict again. */
    @Test
    fun `a silence keeps a verdict and ends the work that has none yet`() =
        runTest {
            listOf(verdict, InvestigationState.Running(NOW), InvestigationState.Waiting).forEach { state ->
                source.groups.clear()
                refresh()
                source.groups += group(disk)
                refresh()
                investigate(state)

                source.groups[0] = group(disk.copy(state = AlertState.SILENCED))
                refresh()
                assertEquals("$state", state == verdict, node in stored())

                source.groups[0] = group(disk)
                refresh()
                val again =
                    display.plans
                        .last()
                        .show
                        .single()
                assertEquals(verdict.takeIf { state == it }, again.investigation)
            }
        }

    /** The process can end without a word. */
    @Test
    fun `a run that is older than its limit loses its line`() =
        runTest {
            source.groups += group(disk)
            refresh()
            investigate(InvestigationState.Running(NOW))

            clock.pass(Investigation.TIME_LIMIT)
            refresh()
            assertEquals(emptyList<Any>(), display.investigations)

            clock.pass(Duration.ofSeconds(1))
            refresh()
            assertEquals(listOf(node to null), display.investigations)
            assertEquals(InvestigationState.Waiting, stored()[node]?.state)
        }

    private suspend fun refresh() = notifier.refresh(SAMPLE_PROFILE)

    private suspend fun investigate(state: InvestigationState) {
        val work = Investigation(alerts = listOf(disk), queuedAt = NOW, state = state)
        investigations.updateState(SAMPLE_PROFILE.id) { it.copy(groups = mapOf(node to work)) }
    }

    private suspend fun stored() = investigations.state(SAMPLE_PROFILE.id).first().groups

    private inner class Listener : NewAlertListener {
        val names = mutableListOf<List<String?>>()
        val plansBefore = mutableListOf<Int>()
        val gone = mutableListOf<Set<NotificationKey>>()
        var work: suspend () -> Unit = {}

        override suspend fun onShown(
            profile: Profile,
            notifications: List<AlertNotification>,
        ) {
            names += notifications.map { it.alerts.first().name }
            plansBefore += display.plans.size
            work()
        }

        override suspend fun onGone(
            profile: Profile,
            groups: Set<NotificationKey>,
        ) {
            gone += groups
        }
    }
}
