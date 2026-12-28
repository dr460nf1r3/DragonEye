package org.dr460nf1r3.dragoneye.push.notifications

import android.Manifest
import android.app.Notification
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = PhoneApplication::class)
class AndroidNotificationDisplayTest {
    private val phone = Phone()
    private val display = phone.display

    @Test
    fun `says the severity, the name and the summary, with a line for each more alert`() =
        runTest {
            val alerts =
                arrayOf(
                    firing("Disk", summary = "Disk is full"),
                    firing("Web", severity = "warning"),
                    firing("Job", severity = "x"),
                )

            display.show(SAMPLE_PROFILE, planOf(notificationOf(*alerts)))

            assertEquals("Critical: Disk", phone.single.title)
            assertEquals("Disk is full", phone.single.text)
            assertEquals(listOf("Disk is full", "Warning: Web", "Other: Job"), phone.single.lines)
            assertEquals("Home", phone.single.extras.getString(Notification.EXTRA_SUB_TEXT))
            assertEquals(STARTED.toEpochMilli(), phone.single.`when`)
        }

    @Test
    fun `counts the alerts that have no place`() =
        runTest {
            display.show(SAMPLE_PROFILE, planOf(notificationOf(*Array(9) { firing("A$it") })))

            assertEquals(List(6) { "Critical: A${it + 1}" } + "And 2 more alerts", phone.single.lines)
        }

    @Test
    fun `an alert without a name and a summary is still readable`() =
        runTest {
            val alert = firing("Disk").copy(labels = emptyMap())

            display.show(SAMPLE_PROFILE, planOf(notificationOf(alert)))

            assertEquals("Other: Alert without a name", phone.single.title)
        }

    @Test
    fun `two profiles with the same group have two notifications`() =
        runTest {
            display.show(SAMPLE_PROFILE, planOf(notificationOf(firing("Disk"))))
            display.show(OFFICE, planOf(notificationOf(firing("Disk"))))
            assertEquals(2, phone.shown.size)

            display.show(OFFICE, cancelOf(NODE))
            assertEquals("Home", phone.single.extras.getString(Notification.EXTRA_SUB_TEXT))
        }

    @Test
    fun `the worst alert decides the channel, and a silent delivery keeps it`() =
        runTest {
            suspend fun show(
                severity: String,
                delivery: Delivery,
            ): Notification {
                display.show(SAMPLE_PROFILE, planOf(notificationOf(firing("Disk", severity), delivery = delivery)))
                return phone.single
            }

            val loud = show("warning", Delivery.SOUND)
            val silent = show("warning", Delivery.SILENT)

            assertEquals("Warnings", phone.manager.getNotificationChannel(loud.channelId).name)
            assertEquals(loud.channelId, silent.channelId)
            assertEquals(listOf(false, true), listOf(loud.isSilent, silent.isSilent))
            assertNotEquals(loud.channelId, show("critical", Delivery.SOUND).channelId)
        }

    @Test
    fun `an update does not bring back a notification that the user removed`() =
        runTest {
            val update = notificationOf(firing("Web"), delivery = Delivery.SILENT, isUpdateOnly = true)
            display.show(SAMPLE_PROFILE, planOf(update))
            assertTrue(phone.shown.isEmpty())

            display.show(SAMPLE_PROFILE, planOf(notificationOf(firing("Disk"), firing("Web"))))
            display.show(SAMPLE_PROFILE, planOf(update))
            assertEquals("Critical: Web", phone.single.title)
        }

    @Test
    fun `the lock screen shows only the number of alerts`() =
        runTest {
            val alerts =
                arrayOf(firing("Disk", summary = "Disk is full"), firing("Web"), firing("Job", severity = "warning"))

            display.show(SAMPLE_PROFILE, planOf(notificationOf(*alerts)))

            assertEquals(Notification.VISIBILITY_PRIVATE, phone.single.visibility)
            val public = phone.single.publicVersion
            assertEquals("2 critical alerts, 1 warning", public.text)
            val content = public.extras.toString()
            assertTrue("2 critical" in content)
            val secrets = listOf("Disk", "Web", "Job", "secret-host", "Home")
            assertEquals(emptyList<String>(), secrets.filter { it in content })
            assertEquals(emptyList<String>(), public.actionTitles)
        }

    @Test
    fun `a write needs the unlock of the phone unless the user permits it and has no app lock`() =
        runTest {
            suspend fun unlocks(): List<Boolean> {
                display.show(SAMPLE_PROFILE, planOf(notificationOf(firing("Disk"))))
                assertEquals(listOf("Acknowledge", "Silence 1h", "Open"), phone.single.actionTitles)
                return phone.single.actions
                    .take(2)
                    .map { it.isAuthenticationRequired }
            }

            assertEquals(listOf(true, true), unlocks())
            phone.store.updateRules { it.copy(areLockScreenActionsEnabled = true) }
            assertEquals(listOf(false, false), unlocks())
            phone.appLock.setEnabled(true)
            assertEquals(listOf(true, true), unlocks())
        }

    @Test
    fun `another app cannot change the actions`() =
        runTest {
            display.show(SAMPLE_PROFILE, planOf(notificationOf(firing("Disk"))))

            assertTrue(phone.single.actions.all { it.actionIntent.isImmutable })
        }

    @Test
    fun `a touch and the last action open the alerts of the group`() =
        runTest {
            display.show(SAMPLE_PROFILE, planOf(notificationOf(firing("Disk"))))

            val target = "${SAMPLE_PROFILE.id} {job=node}"
            assertEquals(target, phone.single.contentIntent.target)
            val open = phone.single.action("Open")
            assertEquals(target, open.actionIntent.target)
        }

    @Test
    fun `says that it cannot read an alert until it can`() =
        runTest {
            val error = StackError.RedirectedToLogin("secret-host")
            display.showUnreadable(SAMPLE_PROFILE, error, Delivery.SOUND)

            assertEquals("New alert that the app cannot read", phone.single.title)
            assertEquals("Login page instead of data", phone.single.text)
            assertEquals("${SAMPLE_PROFILE.id} error", phone.single.contentIntent.target)
            assertFalse(phone.single.isSilent)
            assertTrue(phone.single.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)
            assertEquals("Login page instead of data", phone.single.publicVersion.text)

            display.showUnreadable(SAMPLE_PROFILE, error, Delivery.SILENT)
            assertTrue(phone.single.isSilent)

            display.show(OFFICE, planOf())
            assertEquals(1, phone.shown.size)
            display.show(SAMPLE_PROFILE, planOf())
            assertTrue(phone.shown.isEmpty())
        }

    @Test
    fun `takes everything of one profile away, also a Live Update and the result of an action`() =
        runTest {
            phone.source.alerts += firing("Disk")
            phone.display.show(SAMPLE_PROFILE, planOf(notificationOf(firing("Disk"))))
            phone.touch("Acknowledge")
            phone.display.showSilences(SAMPLE_PROFILE, silencePlanOf())
            phone.display.showUnreadable(SAMPLE_PROFILE, StackError.SignedOut, Delivery.SOUND)
            phone.display.show(OFFICE, planOf(notificationOf(firing("Web"))))
            assertEquals(4, phone.shown.size)

            phone.display.removeAlerts(SAMPLE_PROFILE.id)
            assertEquals(setOf("home/unreadable", "office/node"), phone.shown.keys)

            phone.display.removeAll(SAMPLE_PROFILE.id)
            assertEquals(setOf("office/node"), phone.shown.keys)
        }

    @Test
    fun `without the permission it shows nothing`() =
        runTest {
            shadowOf(phone.application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
            shadowOf(phone.manager).setNotificationsEnabled(false)

            assertFalse(display.canShow())
            display.show(SAMPLE_PROFILE, planOf(notificationOf(firing("Disk"), key = NotificationKey("web"))))
            assertTrue(phone.shown.isEmpty())
        }
}
