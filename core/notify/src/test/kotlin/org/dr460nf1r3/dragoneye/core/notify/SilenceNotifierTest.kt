package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRefreshQueue
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalTime

class SilenceNotifierTest {
    private val control = FakeSilenceControl()
    private val store = FakeNotificationStore()
    private val display = FakeNotificationDisplay()
    private var user: Outcome<String> = Outcome.Success("Dragon")
    private val shown =
        ShownNotifications(
            store = store,
            display = display,
            profiles = FakeProfileStore(SAMPLE_PROFILE),
            isSignedIn = { user is Outcome.Success },
        )
    private val queue = FakeRefreshQueue()
    private var now = NOW
    private val mine = silence("mine", end = NOW + Duration.ofMinutes(10))
    private val other = silence("other", end = NOW + Duration.ofMinutes(10), creator = "Somebody")

    @Test
    fun `shows a silence once, also when two refreshes run at the same time`() =
        runTest {
            control.silences += mine
            val slow =
                object : SilenceControl by control {
                    override suspend fun silences(profile: Profile) = control.silences(profile).also { yield() }
                }
            val notifier = notifier(slow)

            List(3) { launch { notifier.refresh(SAMPLE_PROFILE) } }.forEach { it.join() }

            assertEquals(listOf("mine"), shownNames())
        }

    @Test
    fun `counts only the silences of the user until the user wants all`() =
        runTest {
            control.silences += listOf(mine, other)
            refresh()
            assertEquals(listOf("mine"), shownNames())

            changeRule { it.copy(isForAll = true) }
            refresh()

            assertEquals(listOf("mine", "other"), shownNames())
            assertEquals(listOf(true, false), display.silencePlans.flatMap { it.show }.map { it.isOwn })
        }

    @Test
    fun `the user chooses the lead time`() =
        runTest {
            control.silences += mine
            changeRule { it.copy(leadMinutes = 5) }

            refresh()

            assertEquals(emptyList<String>(), shownNames())
            assertEquals(NOW + Duration.ofMinutes(5), queue.wakeUps[SAMPLE_PROFILE.id])
        }

    @Test
    fun `off removes what is there and asks nothing`() =
        runTest {
            control.silences += listOf(mine, silence("later", end = NOW + Duration.ofHours(2)))
            refresh()
            assertEquals(1, queue.wakeUps.size)
            changeRule { it.copy(isOn = false) }
            control.error = StackError.Unreachable

            assertEquals(Outcome.Success(Unit), refresh())

            assertEquals(setOf(mine.id), display.silencePlans.last().cancel)
            assertEquals(emptyMap<Any, Instant>(), queue.wakeUps)
            assertEquals(emptyMap<SilenceId, Instant>(), store.state(SAMPLE_PROFILE.id).first().silences)
        }

    @Test
    fun `is silent in the quiet hours by the clock of the phone`() =
        runTest {
            store.updateRules { it.copy(quietHours = QuietHours(start = LocalTime.of(5, 0), end = LocalTime.of(7, 0))) }
            control.silences += mine

            refresh()

            assertEquals(
                Delivery.SILENT,
                display.silencePlans
                    .single()
                    .show
                    .single()
                    .delivery,
            )
        }

    @Test
    fun `makes a sound outside the quiet hours`() =
        runTest {
            control.silences += mine

            refresh()

            assertEquals(
                Delivery.SOUND,
                display.silencePlans
                    .single()
                    .show
                    .single()
                    .delivery,
            )
        }

    /** The wake-up that is already there must stay, because it is the only way to the silence. */
    @Test
    fun `a failure changes nothing and says why`() =
        runTest {
            control.silences += listOf(mine, silence("later", end = NOW + Duration.ofHours(2)))
            refresh()
            val state = store.state(SAMPLE_PROFILE.id).first()
            val wakeUps = queue.wakeUps.toMap()

            control.error = StackError.Unreachable
            assertEquals(Outcome.Failure(StackError.Unreachable), refresh())
            control.error = null
            user = Outcome.Failure(StackError.SignedOut)
            assertEquals(Outcome.Failure(StackError.SignedOut), refresh())

            assertEquals(1, display.silencePlans.size)
            assertEquals(state, store.state(SAMPLE_PROFILE.id).first())
            assertEquals(wakeUps, queue.wakeUps)
        }

    @Test
    fun `a phone that was off tells it at the next refresh, but not after the end`() =
        runTest {
            control.silences += silence("missed", end = NOW + Duration.ofMinutes(60))
            now = NOW + Duration.ofMinutes(58)
            refresh()
            assertEquals(listOf("missed"), shownNames())

            now = NOW + Duration.ofMinutes(60)
            refresh()
            assertEquals(setOf(SilenceId("missed")), display.silencePlans.last().cancel)
        }

    @Test
    fun `without the permission a silence stays new`() =
        runTest {
            control.silences += mine
            display.isPermitted = false
            refresh()
            assertEquals(emptyList<String>(), shownNames())

            display.isPermitted = true
            refresh()

            assertEquals(listOf("mine"), shownNames())
        }

    private suspend fun refresh() = notifier(control).refresh(SAMPLE_PROFILE)

    private fun notifier(control: SilenceControl) =
        SilenceNotifier(silences = control, shown = shown, queue = queue, creator = { user }) {
            now.atZone(CLOCK.zone)
        }

    private suspend fun changeRule(change: (SilenceRule) -> SilenceRule) {
        store.updateRules { it.copy(silences = change(it.silences)) }
    }

    private fun shownNames() = display.silencePlans.flatMap { it.show }.map { it.silence.id.value }
}
