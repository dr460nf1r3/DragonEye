package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeInvestigationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRefreshQueue
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

/** An answer or a push that arrives while the user leaves a profile must not bring its alerts back. */
class ShownNotificationsTest {
    private val source = FakeAlertSource()
    private val store = FakeNotificationStore()
    private val display = FakeNotificationDisplay()
    private val profiles = FakeProfileStore(SAMPLE_PROFILE)
    private var isSignedIn = true
    private val shown =
        ShownNotifications(store = store, display = display, profiles = profiles, isSignedIn = { isSignedIn })
    private val named = RefreshScope.Alerts(setOf(Fingerprint("Disk")))

    @Test
    fun `an answer that arrives after a sign-out shows nothing and leaves nothing`() =
        isWithoutAlertsAfter { signOut() }

    @Test
    fun `an answer of the old Grafana shows nothing at the new one`() =
        isWithoutAlertsAfter {
            shown.forget(SAMPLE_PROFILE.id, ProfileEnd.MOVED)
            profiles.save(SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org"))
            shown.forget(SAMPLE_PROFILE.id, ProfileEnd.MOVED)
        }

    @Test
    fun `a full storage is a failure, and a removed profile has nothing left`() =
        runTest {
            store.error = StackError.StorageFailed
            val failure = Outcome.Failure(StackError.StorageFailed)
            assertEquals(failure, shown.forget(SAMPLE_PROFILE.id, ProfileEnd.SIGNED_OUT))

            profiles.delete(SAMPLE_PROFILE.id)

            assertEquals(Outcome.Success(Unit), shown.forget(SAMPLE_PROFILE.id, ProfileEnd.SIGNED_OUT))
        }

    @Test
    fun `an answer for a deleted profile shows nothing`() = isWithoutAlertsAfter { profiles.delete(SAMPLE_PROFILE.id) }

    @Test
    fun `a push that waited for a network says nothing after a sign-out`() =
        runTest {
            signOut()
            source.error = StackError.SignedOut

            notifier(source).refresh(SAMPLE_PROFILE, named)

            assertNull(display.unreadable)
            assertEquals(RefreshScope.Everything(), store.state(SAMPLE_PROFILE.id).first().waiting)
        }

    @Test
    fun `a push after the end of the session says that there is an alert, and the next login shows it`() =
        runTest {
            store.updateState(SAMPLE_PROFILE.id) { it.copy(device = DeviceId("phone"), waiting = named) }
            isSignedIn = false
            shown.forget(SAMPLE_PROFILE.id, ProfileEnd.SESSION_ENDED)
            assertEquals(RefreshScope.Everything(), store.state(SAMPLE_PROFILE.id).first().waiting)
            source.error = StackError.SignedOut
            notifier(source).refresh(SAMPLE_PROFILE, named)
            assertNotNull(display.unreadable)

            isSignedIn = true
            source.error = null
            source.groups += group(alert("Disk"))
            assertEquals(1, alertsAfterRefreshWithoutNames())
        }

    @Test
    fun `a sign-out leaves the choices of the user and no notification`() =
        runTest {
            val choices = ProfileNotifications(receivers = setOf("phone"), pollingMinutes = 30)
            store.updateState(SAMPLE_PROFILE.id) { choices.copy(silences = mapOf(SilenceId("one") to Instant.EPOCH)) }
            source.groups += group(alert("Disk"))
            notifier(source).refresh(SAMPLE_PROFILE)
            display.showUnreadable(SAMPLE_PROFILE, StackError.Unreachable, Delivery.SOUND)

            signOut()

            assertEquals(choices, store.state(SAMPLE_PROFILE.id).first())
            assertNull(display.unreadable)
        }

    /** The message has no text of an alert, and it tells the user to sign in again. */
    @Test
    fun `the end of a session keeps the message that the app cannot read an alert`() =
        runTest {
            display.showUnreadable(SAMPLE_PROFILE, StackError.SignedOut, Delivery.SOUND)

            shown.forget(SAMPLE_PROFILE.id, ProfileEnd.SESSION_ENDED)

            assertEquals(StackError.SignedOut to Delivery.SOUND, display.unreadable)
        }

    /** The user no longer sees the alert, and only a poll or Alertmanager itself would repeat it. */
    @Test
    fun `an alert that the user saw comes back after the session ended and the same user signed in`() =
        runTest {
            source.groups += group(alert("Disk"))
            notifier(source).refresh(SAMPLE_PROFILE)
            shown.forget(SAMPLE_PROFILE.id, ProfileEnd.SESSION_ENDED)
            assertEquals(emptyList<NotificationPlan>(), display.plans)

            assertEquals(1, alertsAfterRefreshWithoutNames())
        }

    @Test
    fun `without the permission of Android a push of the old Grafana leaves no name`() =
        runTest {
            display.isPermitted = false
            profiles.save(SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org"))

            notifier(source).refresh(SAMPLE_PROFILE, named)

            assertEquals(ProfileNotifications(), store.state(SAMPLE_PROFILE.id).first())
        }

    private suspend fun alertsAfterRefreshWithoutNames(): Int {
        notifier(source).refresh(SAMPLE_PROFILE, RefreshScope.Alerts(emptySet()))
        return display.plans.sumOf { it.show.size }
    }

    private suspend fun signOut() {
        shown.forget(SAMPLE_PROFILE.id, ProfileEnd.SIGNED_OUT)
        isSignedIn = false
        shown.forget(SAMPLE_PROFILE.id, ProfileEnd.SIGNED_OUT)
    }

    private fun isWithoutAlertsAfter(eventWhileAnswersAreOnTheirWay: suspend () -> Unit) =
        runTest {
            source.groups += group(alert("Disk"))
            val silences = FakeSilenceControl()
            silences.silences += silence("mine", end = NOW + Duration.ofMinutes(10))
            val lateAlerts =
                object : AlertSource by source {
                    override suspend fun groups(profile: Profile): Outcome<List<AlertGroup>> =
                        source.groups(profile).also { eventWhileAnswersAreOnTheirWay() }
                }
            val lateSilences =
                object : SilenceControl by silences {
                    override suspend fun silences(profile: Profile) =
                        silences.silences(profile).also { eventWhileAnswersAreOnTheirWay() }
                }

            notifier(lateAlerts).refresh(SAMPLE_PROFILE)
            silenceNotifier(lateSilences).refresh(SAMPLE_PROFILE)

            assertEquals(emptyList<NotificationPlan>(), display.plans)
            assertEquals(emptyList<SilencePlan>(), display.silencePlans)
            assertEquals(ProfileNotifications(), store.state(SAMPLE_PROFILE.id).first())
        }

    private fun notifier(source: AlertSource) =
        AlertNotifier(
            source = source,
            shown = shown,
            clock = CLOCK,
            investigations = FakeInvestigationStore(),
            listener = { _, _ -> },
        ) { CLOCK.zone }

    private fun silenceNotifier(control: SilenceControl) =
        SilenceNotifier(
            silences = control,
            shown = shown,
            queue = FakeRefreshQueue(),
            creator = { Outcome.Success("Dragon") },
            now = { NOW.atZone(CLOCK.zone) },
        )
}
