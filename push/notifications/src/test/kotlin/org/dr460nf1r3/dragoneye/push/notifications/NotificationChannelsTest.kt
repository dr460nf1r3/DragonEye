package org.dr460nf1r3.dragoneye.push.notifications

import android.app.NotificationManager
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = PhoneApplication::class)
class NotificationChannelsTest {
    private val phone = Phone()

    @Test
    fun `each profile has a group with a channel for each severity, the errors, the silences and the bundles`() {
        phone.channels.replaceProfiles(listOf(SAMPLE_PROFILE, OFFICE))

        val groups = phone.manager.notificationChannelGroups.associate { it.name to it.id }
        assertEquals(setOf("Home", "Office"), groups.keys)
        val channels = phone.manager.notificationChannels.filter { it.group == groups["Office"] }
        val importance = channels.associate { it.name.toString() to it.importance }
        val expected =
            mapOf(
                "Critical alerts" to NotificationManager.IMPORTANCE_HIGH,
                "Warnings" to NotificationManager.IMPORTANCE_DEFAULT,
                "Information" to NotificationManager.IMPORTANCE_DEFAULT,
                "Other alerts" to NotificationManager.IMPORTANCE_DEFAULT,
                "Alerts that cannot be read" to NotificationManager.IMPORTANCE_HIGH,
                "Silences that end soon" to NotificationManager.IMPORTANCE_DEFAULT,
                "Groups of notifications" to NotificationManager.IMPORTANCE_LOW,
            )
        assertEquals(expected, importance)
    }

    @Test
    fun `a deleted profile loses its channels and its notifications`() =
        runTest {
            phone.display.show(SAMPLE_PROFILE, planOf(notificationOf(firing("Disk"))))
            phone.display.show(OFFICE, planOf(notificationOf(firing("Web"))))

            phone.channels.replaceProfiles(listOf(OFFICE.copy(name = "Work")))

            assertEquals(listOf("Work"), phone.manager.notificationChannelGroups.map { it.name })
            assertEquals("Critical: Web", phone.single.title)
        }
}
