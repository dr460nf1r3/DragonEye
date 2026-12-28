package org.dr460nf1r3.dragoneye.update

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import org.dr460nf1r3.dragoneye.testing.fakes.FakeReleaseSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class UpdateNotificationTest {
    private val application = RuntimeEnvironment.getApplication()
    private val manager = application.getSystemService(NotificationManager::class.java)
    private val display = UpdateNotification(application, FakeReleaseSource())

    @Test
    fun `is quiet, visible on the lock screen and names the version`() {
        permit()

        display.announce(NEW)

        val channel = manager.notificationChannels.single()
        assertEquals("App updates" to NotificationManager.IMPORTANCE_LOW, "${channel.name}" to channel.importance)
        val shown = shadowOf(manager).allNotifications.single()
        assertEquals("DragonEye 1.3.0 is available", shown.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(Notification.VISIBILITY_PUBLIC, shown.visibility)
        assertNotEquals(0, shown.flags and Notification.FLAG_AUTO_CANCEL)
    }

    @Test
    fun `a tap opens the release page of the newest version`() {
        permit()
        display.announce(NEW)
        display.announce(NEW.copy(patch = 1))

        val tap = shadowOf(manager).allNotifications.single().contentIntent
        tap.send()

        val opened = shadowOf(application).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW to "https://releases.example/1.3.1", opened.action to opened.dataString)
    }

    @Test
    fun `without the permission there is no notification and no question`() {
        display.announce(NEW)

        assertEquals(0, shadowOf(manager).size())
        assertEquals(null, shadowOf(application).nextStartedActivity)
    }

    private fun permit() = shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
}
