package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(application = PhoneApplication::class)
class SilenceCardsTest {
    private val phone = Phone()
    private val display = phone.display

    @Test
    fun `says which silence ends and who made it, in its own channel`() =
        runTest {
            display.showSilences(SAMPLE_PROFILE, silencePlanOf(isOwn = false))

            assertEquals("Silence ends soon", phone.single.title)
            assertEquals("instance=\"secret-host\"", phone.single.text)
            assertEquals(listOf("instance=\"secret-host\"", "New disk", "By Dragon"), phone.single.lines)
            assertEquals("Home", phone.single.extras.getString(Notification.EXTRA_SUB_TEXT))
            val channel = phone.manager.getNotificationChannel(phone.single.channelId)
            assertEquals("Silences that end soon", channel.name)
            assertEquals("${SAMPLE_PROFILE.id} silences", phone.single.contentIntent.target)
        }

    @Test
    fun `does not tell the user their own name, and names an acknowledgement`() =
        runTest {
            val acknowledgement = MAINTENANCE.copy(comment = "ACK! New disk")

            display.showSilences(SAMPLE_PROFILE, silencePlanOf(acknowledgement))

            assertEquals("Acknowledgement ends soon", phone.single.title)
            assertEquals(listOf("instance=\"secret-host\"", "ACK! New disk"), phone.single.lines)
        }

    @Test
    fun `Android counts down and removes the notification at the end`() =
        runTest {
            display.showSilences(SAMPLE_PROFILE, silencePlanOf())

            assertEquals(SILENCE_END, phone.single.countdownEnd)
            assertTrue(phone.single.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
            assertTrue(phone.single.extras.getBoolean(Notification.EXTRA_SHOW_WHEN))
            assertEquals(Duration.ofMinutes(10).toMillis(), phone.single.timeoutAfter)
        }

    @Test
    @Config(shadows = [LiveUpdateShadow::class])
    fun `a silence of the user is a Live Update`() =
        runTest {
            display.showSilences(SAMPLE_PROFILE, silencePlanOf())

            assertTrue(NotificationCompat.isRequestPromotedOngoing(phone.single))
            assertTrue(phone.single.hasPromotableCharacteristics())
            assertTrue(phone.single.isOngoing)
        }

    @Test
    fun `without the permission for a Live Update it is a usual notification that a swipe removes`() =
        runTest {
            display.showSilences(SAMPLE_PROFILE, silencePlanOf())

            assertFalse(NotificationCompat.isRequestPromotedOngoing(phone.single))
            assertFalse(phone.single.isOngoing)
        }

    @Test
    @Config(shadows = [LiveUpdateShadow::class])
    fun `a silence of another person is not a Live Update`() =
        runTest {
            display.showSilences(SAMPLE_PROFILE, silencePlanOf(isOwn = false))

            assertFalse(NotificationCompat.isRequestPromotedOngoing(phone.single))
            assertFalse(phone.single.isOngoing)
        }

    @Test
    fun `asks for the permission that Android wants for a Live Update`() {
        val permissions =
            phone.application.packageManager
                .getPackageInfo(phone.application.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                .orEmpty()

        assertTrue("android.permission.POST_PROMOTED_NOTIFICATIONS" in permissions)
    }

    @Test
    fun `the lock screen shows only that a silence ends`() =
        runTest {
            display.showSilences(SAMPLE_PROFILE, silencePlanOf(isOwn = false))

            assertEquals(Notification.VISIBILITY_PRIVATE, phone.single.visibility)
            val public = phone.single.publicVersion
            assertEquals("Silence ends soon", public.title)
            assertEquals(SILENCE_END, public.countdownEnd)
            val secrets = listOf("instance", "secret-host", "New disk", "Dragon", "Home")
            assertEquals(emptyList<String>(), secrets.filter { it in public.extras.toString() })
            assertEquals(emptyList<String>(), public.actionTitles)
        }

    @Test
    fun `the actions need the unlock of the phone unless the user permits them`() =
        runTest {
            suspend fun unlocks(): List<Boolean> {
                display.showSilences(SAMPLE_PROFILE, silencePlanOf())
                assertEquals(listOf("Extend 1 hour", "Extend 4 hours", "End now"), phone.single.actionTitles)
                return phone.single.actions.map { it.isAuthenticationRequired }
            }

            assertEquals(List(3) { true }, unlocks())
            phone.store.updateRules { it.copy(areLockScreenActionsEnabled = true) }
            assertEquals(List(3) { false }, unlocks())
            phone.appLock.setEnabled(true)
            assertEquals(List(3) { true }, unlocks())
        }

    @Test
    fun `makes a sound only for a loud delivery`() =
        runTest {
            display.showSilences(SAMPLE_PROFILE, silencePlanOf())
            assertFalse(phone.single.isSilent)

            display.showSilences(SAMPLE_PROFILE, silencePlanOf(delivery = Delivery.SILENT))
            assertTrue(phone.single.isSilent)
        }

    @Test
    fun `an update corrects the countdown but does not bring back a removed notification`() =
        runTest {
            val later = MAINTENANCE.copy(end = SILENCE_END + Duration.ofMinutes(3))
            val update = silencePlanOf(later, delivery = Delivery.SILENT, isUpdateOnly = true)
            display.showSilences(SAMPLE_PROFILE, update)
            assertTrue(phone.shown.isEmpty())

            display.showSilences(SAMPLE_PROFILE, silencePlanOf())
            display.showSilences(SAMPLE_PROFILE, update)
            assertEquals(later.end, phone.single.countdownEnd)
        }

    @Test
    fun `goes when the silence is over, and only in its profile`() =
        runTest {
            display.showSilences(SAMPLE_PROFILE, silencePlanOf())
            display.showSilences(OFFICE, silencePlanOf())
            display.show(OFFICE, planOf())
            assertEquals(2, phone.shown.size)

            display.showSilences(OFFICE, SILENCE_IS_OVER)
            assertEquals("Home", phone.single.extras.getString(Notification.EXTRA_SUB_TEXT))
        }
}
