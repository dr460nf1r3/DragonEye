package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Activity
import android.app.Notification
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.NotificationPlan
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(application = PhoneApplication::class)
class NotificationActionReceiverTest {
    private val phone = Phone()
    private val disk = firing("Disk", summary = "Disk is full")

    @Before
    fun showAlert() {
        phone.source.alerts += disk
        show(planOf(notificationOf(disk)))
    }

    @Test
    fun `acknowledges, tells it without a sound and goes after 10 seconds`() {
        phone.touch("Acknowledge")

        assertTrue(
            phone.silences.saved
                .single()
                .comment
                .startsWith("ACK!"),
        )
        assertEquals("Critical: Disk", phone.single.title)
        assertEquals("Acknowledged", phone.single.text)
        assertEquals(listOf("Undo"), phone.single.actionTitles)
        assertEquals(10_000, phone.single.timeoutAfter)
        assertTrue(phone.single.isSilent)
    }

    @Test
    fun `silences for one hour`() {
        phone.touch("Silence 1h")

        assertEquals(
            STARTED + Duration.ofHours(1),
            phone.silences.saved
                .single()
                .end,
        )
        assertEquals("Silenced", phone.single.text)
    }

    @Test
    fun `undo ends the silence and brings the alert back without a sound`() {
        phone.touch("Acknowledge")

        phone.touch("Undo")

        assertEquals(
            SilenceState.EXPIRED,
            phone.silences.silences
                .single()
                .state,
        )
        assertEquals("Disk is full", phone.single.text)
        assertEquals(listOf("Acknowledge", "Silence 1h", "Open"), phone.single.actionTitles)
        assertEquals(0, phone.single.timeoutAfter)
        assertTrue(phone.single.isSilent)
    }

    /** The refresh forgets the silenced alerts, so they are new after the silence. It must not show other ones. */
    @Test
    fun `refreshes after a change with only the alerts that can be new`() {
        phone.touch("Acknowledge")
        phone.touch("Undo")

        val scopes = listOf(RefreshScope.naming(emptySet()), RefreshScope.naming(setOf(disk.fingerprint)))
        assertEquals(scopes.map { SAMPLE_PROFILE.id to it }, phone.queue.refreshes)
    }

    @Test
    fun `the refresh after an action does not take the undo away`() {
        phone.touch("Acknowledge")

        show(cancelOf(NODE))

        assertEquals("Acknowledged", phone.single.text)
    }

    @Test
    fun `an undo that failed can run again`() {
        phone.touch("Acknowledge")
        phone.silences.error = StackError.Unreachable

        phone.touch("Undo")
        assertEquals("Not taken back: Server not reachable", phone.single.text)
        assertEquals(0, phone.single.timeoutAfter)

        phone.silences.error = null
        phone.touch("Undo")
        assertEquals("Disk is full", phone.single.text)
    }

    @Test
    fun `a failed action says why and can run again`() {
        phone.silences.error = StackError.Forbidden("secret reason")

        repeat(2) { phone.touch("Acknowledge") }
        assertEquals("Not acknowledged: Not permitted", phone.single.text)
        assertEquals(listOf("Not acknowledged: Not permitted", "Disk is full"), phone.single.lines)
        assertEquals(emptyList<Any>(), phone.queue.refreshes)

        phone.silences.error = null
        phone.touch("Acknowledge")
        assertEquals("Acknowledged", phone.single.text)
    }

    @Test
    fun `a lost answer does not say that nothing happened`() {
        phone.silences.areAnswersLost = true

        phone.touch("Acknowledge")

        assertEquals(
            "No answer, so the result is not known. Open the app to check the silences.",
            phone.single.text,
        )
        assertEquals(listOf("Open"), phone.single.actionTitles)
        assertEquals("It removes the notification of a silenced alert", 1, phone.queue.refreshes.size)
    }

    @Test
    fun `the notification goes when the alerts ended`() {
        phone.source.alerts.clear()

        phone.touch("Acknowledge")

        assertTrue(phone.shown.isEmpty())
        assertEquals(1, phone.queue.refreshes.size)
    }

    @Test
    fun `a decision happens in the app, which the user opens`() {
        phone.source.alerts += List(11) { disk.copy(fingerprint = firing("A$it").fingerprint) }

        phone.touch("Acknowledge")

        assertEquals("Nothing is changed. Open the app to confirm it.", phone.single.text)
        assertEquals(listOf("Open"), phone.single.actionTitles)
        assertEquals(phone.single.contentIntent, phone.single.action("Open").actionIntent)
        assertNull(shadowOf(phone.application).nextStartedActivity)
    }

    @Test
    fun `a rule that changed later stops a write on the locked phone`() {
        permitOnLockScreen()
        runBlocking { phone.appLock.setEnabled(true) }
        phone.setLocked(true)

        phone.touch("Acknowledge")
        assertTrue(phone.silences.saved.isEmpty())
        assertEquals("Unlock the phone and try again", phone.single.text)
        assertTrue(phone.single.action("Acknowledge").isAuthenticationRequired)

        phone.setLocked(false)
        phone.touch("Acknowledge")
        assertEquals("Acknowledged", phone.single.text)
    }

    @Test
    fun `the locked phone acknowledges and takes it back if the user permits it`() {
        permitOnLockScreen()
        phone.setLocked(true)

        phone.touch("Acknowledge")
        assertFalse(phone.single.action("Undo").isAuthenticationRequired)
        phone.touch("Undo")

        assertEquals(1, phone.silences.saved.size)
        assertEquals("Disk is full", phone.single.text)
    }

    @Test
    fun `an undo on the locked phone has the same rule as its action`() {
        phone.touch("Acknowledge")
        assertTrue(phone.single.action("Undo").isAuthenticationRequired)
        phone.setLocked(true)

        phone.touch("Undo")

        assertEquals(
            SilenceState.ACTIVE,
            phone.silences.silences
                .single()
                .state,
        )
    }

    /** Android gives the second touch to the receiver when the first one is done. */
    @Test
    fun `a double touch does not take the undo away`() {
        val action = phone.single.action("Acknowledge").actionIntent

        repeat(2) { action.send() }
        phone.idle()

        assertEquals("Acknowledged", phone.single.text)
        assertEquals(1, phone.silences.saved.size)
    }

    @Test
    fun `gives up before Android stops the receiver`() {
        phone.actionSource =
            object : AlertSource by phone.source {
                override suspend fun alerts(profile: Profile): Outcome<List<Alert>> = awaitCancellation()
            }
        var isFinished = false
        val end =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context,
                    intent: Intent,
                ) {
                    isFinished = true
                }
            }
        val touch = shadowOf(phone.single.action("Acknowledge").actionIntent).savedIntent
        phone.application.sendOrderedBroadcast(touch, null, end, null, Activity.RESULT_OK, null, null)
        phone.idle()
        assertEquals("Acknowledging", phone.single.text)
        assertFalse(isFinished)

        phone.pass(Duration.ofSeconds(9))

        assertEquals(
            "No answer, so the result is not known. Open the app to check the silences.",
            phone.single.text,
        )
        assertEquals(listOf("Open"), phone.single.actionTitles)
        assertEquals("It removes the notification of a silenced alert", 1, phone.queue.refreshes.size)
        assertTrue(isFinished)
    }

    @Test
    fun `an action that ends after the sign-out does not bring the alert back`() {
        phone.actionSource =
            object : AlertSource by phone.source {
                override suspend fun alerts(profile: Profile): Outcome<List<Alert>> {
                    phone.isSignedIn = false
                    phone.notifications.forget(profile.id, ProfileEnd.SIGNED_OUT)
                    return phone.source.alerts(profile)
                }
            }

        phone.touch("Acknowledge")

        assertEquals(emptyMap<String, Notification>(), phone.shown)
    }

    @Test
    fun `the notification of a deleted profile goes`() {
        runBlocking { phone.profiles.delete(SAMPLE_PROFILE.id) }

        phone.touch("Acknowledge")

        assertTrue(phone.shown.isEmpty())
        assertTrue(phone.silences.saved.isEmpty())
    }

    @Test
    fun `another app cannot send an action`() {
        val receivers =
            phone.application.packageManager
                .getPackageInfo(phone.application.packageName, PackageManager.GET_RECEIVERS)
                .receivers
                .orEmpty()

        listOf(NotificationActionReceiver::class, NotificationGoneReceiver::class).forEach { receiver ->
            assertFalse(receivers.single { it.name == receiver.java.name }.exported)
        }
    }

    private fun show(plan: NotificationPlan) = runBlocking { phone.display.show(SAMPLE_PROFILE, plan) }

    private fun permitOnLockScreen() {
        runBlocking { phone.store.updateRules { it.copy(areLockScreenActionsEnabled = true) } }
        show(planOf(notificationOf(disk)))
    }
}
