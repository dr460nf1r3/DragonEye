package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val DISK = "home/node"
private const val SILENCE = "home/silence-maintenance"

/** Android shows the notifications of a group as one, whose touch opens what the summary of the group has. */
@RunWith(RobolectricTestRunner::class)
@Config(application = PhoneApplication::class)
class NotificationBundleTest {
    private val phone = Phone()
    private val display = phone.display

    @Test
    fun `a touch on the bundle of a profile opens the alerts of this profile`() =
        runTest {
            listOf(SAMPLE_PROFILE, OFFICE).forEach { profile ->
                showDisk(profile)
                showDisk(profile, key = "quiet", delivery = Delivery.SILENT)
                display.showSilences(profile, silencePlanOf())
                display.showUnreadable(profile, StackError.SignedOut, Delivery.SILENT)
            }

            val opened = phone.shown.mapValues { (_, card) -> phone.bundles[card.group]?.contentIntent?.target }
            assertEquals(phone.shown.mapValues { (tag, _) -> "${ProfileId(tag.substringBefore('/'))} {}" }, opened)
            assertEquals(8, opened.size)
            val names = phone.bundles.values.map { it.extras.getString(Notification.EXTRA_SUB_TEXT) }
            assertEquals(setOf("Home", "Office"), names.toSet())
        }

    @Test
    fun `the result of an action stays in the bundle of its profile`() =
        runTest {
            phone.source.alerts += firing("Disk")
            showDisk()

            phone.touch("Acknowledge")

            assertEquals("Acknowledged", phone.single.text)
            assertEquals(setOf(phone.single.group), phone.bundles.keys)
        }

    @Test
    fun `the bundle goes with its last notification, also if Android removes it at its end`() =
        runTest {
            showDisk(OFFICE)
            showDisk()
            display.showSilences(SAMPLE_PROFILE, silencePlanOf())
            assertEquals(2, phone.bundles.size)

            display.show(SAMPLE_PROFILE, cancelOf(NODE))
            assertEquals(2, phone.bundles.size)
            phone.timeOut(SILENCE)
            assertEquals(1, phone.bundles.size)
            assertEquals(setOf("office/node"), phone.shown.keys)

            showDisk()
            phone.timeOut(DISK)
            assertEquals(1, phone.bundles.size)

            showDisk()
            display.removeAll(SAMPLE_PROFILE.id)
            assertEquals(setOf("office/node"), phone.shown.keys)
            assertEquals(1, phone.bundles.size)
        }

    /** Android forgets a summary together with its group, so a removal that it did not finish must not count. */
    @Test
    @Config(shadows = [SlowShadow::class])
    fun `a new alert survives the end of the last notification while Android is slow`() =
        runTest {
            showDisk()
            val ended = phone.single
            phone.manager.cancel(DISK, 1)

            phone.slowly {
                showDisk(key = "web")
                ended.deleteIntent.send()
                phone.idle()
            }

            assertEquals(setOf("home/web"), phone.shown.keys)
            assertEquals("Android removes the alerts together with the summary", 1, phone.bundles.size)
        }

    @Test
    @Config(shadows = [SlowShadow::class])
    fun `two removals after each other take the bundle away while Android is slow`() =
        runTest {
            showDisk()
            showDisk(key = "web")

            phone.slowly {
                display.show(SAMPLE_PROFILE, cancelOf(NODE))
                display.show(SAMPLE_PROFILE, cancelOf(NotificationKey("web")))
            }

            assertTrue(phone.shown.isEmpty())
        }

    /**
     * Android 16 puts the groups of an app into one with its own summary if three of them have fewer than three
     * notifications of the same importance as their summary.
     */
    @Test
    fun `the bundle makes no sound and is less important than its notifications, which keep their sound`() =
        runTest {
            showDisk()
            showDisk(key = "quiet", delivery = Delivery.SILENT)

            val bundle = phone.bundles.values.single()
            assertEquals(Notification.GROUP_ALERT_CHILDREN, bundle.groupAlertBehavior)
            assertEquals(NotificationManager.IMPORTANCE_LOW, importanceOf(bundle))
            assertEquals(NotificationManager.IMPORTANCE_HIGH, importanceOf(phone.shown.getValue(DISK)))
            assertEquals(
                listOf(false, true),
                phone.shown
                    .toSortedMap()
                    .values
                    .map { it.isSilent },
            )
        }

    @Test
    fun `the lock screen does not show the profile of the bundle`() =
        runTest {
            showDisk()

            val bundle = phone.bundles.values.single()
            assertEquals(Notification.VISIBILITY_PRIVATE, bundle.visibility)
            assertEquals("Alerts and silences", bundle.publicVersion.title)
            val secrets = listOf("Home", "Disk", "secret-host")
            assertEquals(emptyList<String>(), secrets.filter { it in bundle.publicVersion.extras.toString() })
        }

    /** Android removes all notifications of the group after a touch on a summary that goes. */
    @Test
    @Config(shadows = [LiveUpdateShadow::class])
    fun `a touch on the bundle keeps a Live Update`() =
        runTest {
            showDisk()
            assertTrue(
                phone.bundles.values
                    .single()
                    .isAutoCancel,
            )

            display.showSilences(SAMPLE_PROFILE, silencePlanOf())

            assertFalse(
                phone.bundles.values
                    .single()
                    .isAutoCancel,
            )
        }

    /** Android refuses an update if there are too many, and this one can be about an alert. */
    @Test
    fun `an update of an alert does not repeat the bundle`() =
        runTest {
            showDisk()
            val before = phone.bundles.values.single()

            showDisk(delivery = Delivery.SILENT)

            assertTrue(phone.single.isSilent)
            assertSame(before, phone.bundles.values.single())
        }

    @Test
    fun `an alert whose channel the user turned off leaves no bundle`() =
        runTest {
            showDisk()
            display.removeAll(SAMPLE_PROFILE.id)
            phone.manager.notificationChannels
                .single { it.id == "home/critical" }
                .importance = NotificationManager.IMPORTANCE_NONE

            showDisk()

            assertEquals(emptyMap<String, Notification>(), phone.bundles)
        }

    private suspend fun showDisk(
        profile: Profile = SAMPLE_PROFILE,
        key: String = NODE.value,
        delivery: Delivery = Delivery.SOUND,
    ) = display.show(profile, planOf(notificationOf(firing("Disk"), key = NotificationKey(key), delivery = delivery)))

    private fun importanceOf(notification: Notification): Int {
        val channel: NotificationChannel = phone.manager.getNotificationChannel(notification.channelId)
        return channel.importance
    }

    private inline fun Phone.slowly(changes: () -> Unit) {
        val shadow = shadowOf(manager) as SlowShadow
        shadow.answer = manager.activeNotifications
        changes()
        shadow.answer = null
    }
}
