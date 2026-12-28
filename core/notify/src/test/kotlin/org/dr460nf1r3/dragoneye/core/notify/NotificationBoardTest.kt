package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRefreshQueue
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class NotificationBoardTest {
    private val source = FakeAlertSource()
    private val store = FakeNotificationStore()
    private val display = FakeNotificationDisplay()
    private val board = NotificationBoard(store, display)
    private val disk = alert("Disk")

    @Test
    fun `each end of a session removes the notifications of its profile only`() =
        runTest {
            ProfileEnd.entries.forEach { board.forget(SAMPLE_PROFILE.id, it) }

            assertEquals(List(ProfileEnd.entries.size) { SAMPLE_PROFILE.id }, display.removed)
        }

    @Test
    fun `a sign-out leaves the choices of the user, and no alert in the state`() =
        runTest {
            store.updateState(SAMPLE_PROFILE.id) { it.copy(pollingMinutes = 30) }
            source.groups += group(disk)
            notifier(source).refresh(SAMPLE_PROFILE)

            board.forget(SAMPLE_PROFILE.id, ProfileEnd.SIGNED_OUT)

            assertEquals(ProfileNotifications(pollingMinutes = 30), store.state(SAMPLE_PROFILE.id).first())
        }

    /** The user no longer sees the alert, so it must not count as seen. */
    @Test
    fun `an alert that still fires comes back after the next login`() =
        runTest {
            source.groups += group(disk)
            notifier(source).refresh(SAMPLE_PROFILE)

            board.forget(SAMPLE_PROFILE.id, ProfileEnd.SESSION_ENDED)
            notifier(source).refresh(SAMPLE_PROFILE, RefreshScope.Alerts(emptySet()))

            assertEquals(listOf(1, 1), display.plans.map { it.show.size })
        }

    /** The error has no text of an alert, and it tells the user to sign in again. */
    @Test
    fun `only the message about an ended session stays`() =
        runTest {
            display.showUnreadable(SAMPLE_PROFILE, StackError.SignedOut, Delivery.SILENT)
            board.forget(SAMPLE_PROFILE.id, ProfileEnd.SESSION_ENDED)
            assertEquals(StackError.SignedOut to Delivery.SILENT, display.unreadable)

            board.forget(SAMPLE_PROFILE.id, ProfileEnd.SIGNED_OUT)
            assertEquals(null, display.unreadable)
        }

    @Test
    fun `an alert that the app read before the sign-out does not appear after it`() =
        runTest {
            source.groups += group(disk)

            notifier(source.afterRead(::signOut)).refresh(SAMPLE_PROFILE)

            assertEquals(emptyList<NotificationPlan>(), display.plans)
            assertEquals(emptyMap<NotificationKey, Map<Fingerprint, *>>(), shown())
        }

    @Test
    fun `a silence that the app read before the sign-out does not appear after it`() =
        runTest {
            val silences = FakeSilenceControl()
            silences.silences += silence("mine", end = NOW + Duration.ofMinutes(10))
            val slow =
                object : SilenceControl by silences {
                    override suspend fun silences(profile: Profile): Outcome<List<Silence>> =
                        silences.silences(profile).also { signOut() }
                }
            val notifier =
                SilenceNotifier(
                    silences = slow,
                    board = board,
                    queue = FakeRefreshQueue(),
                    creator = { Outcome.Success("Dragon") },
                ) { NOW.atZone(CLOCK.zone) }

            notifier.refresh(SAMPLE_PROFILE)

            assertEquals(emptyList<SilencePlan>(), display.silencePlans)
        }

    @Test
    fun `a sign-out of another profile does not hide an alert`() =
        runTest {
            source.groups += group(disk)
            val slow = source.afterRead { board.forget(ProfileId("office"), ProfileEnd.SIGNED_OUT) }

            notifier(slow).refresh(SAMPLE_PROFILE)

            val plan = display.plans.single()
            assertEquals(1, plan.show.size)
        }

    private suspend fun signOut() = board.forget(SAMPLE_PROFILE.id, ProfileEnd.SIGNED_OUT)

    private suspend fun shown() = store.state(SAMPLE_PROFILE.id).first().shown

    private fun notifier(source: AlertSource) =
        AlertNotifier(source = source, board = board, clock = CLOCK) { CLOCK.zone }
}
