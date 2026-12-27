package org.dr460nf1r3.dragoneye.push

import android.app.PendingIntent
import android.content.Intent
import org.dr460nf1r3.dragoneye.MainActivity
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceListKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class NotificationTargetTest {
    private val links = ActivityLinks(RuntimeEnvironment.getApplication())
    private val home = ProfileId("home")
    private val node = mapOf("job" to "node", "zone" to "eu")

    @Test
    fun `a notification opens the alerts of its group, an error the profile, and a silence the silences`() {
        val group =
            AlertListKey(listOf(LabelMatcher(name = "job", value = "node"), LabelMatcher(name = "zone", value = "eu")))

        assertEquals(group, screenOf(links.open(home, node)))
        assertEquals("a group without labels", AlertListKey(), screenOf(links.open(home, emptyMap())))
        assertEquals(ProfileKey("home"), screenOf(links.open(home, labels = null)))
        assertEquals(SilenceListKey, screenOf(links.openSilences(home)))
    }

    @Test
    fun `each group of each profile has its own link that no other app can change`() {
        val all =
            listOf(
                links.open(home, node),
                links.open(home, node + ("job" to "web")),
                links.open(home, labels = null),
                links.open(home, emptyMap()),
                links.open(ProfileId("office"), node),
                links.openSilences(home),
                links.openSilences(ProfileId("office")),
            )

        assertEquals(all.size, all.toSet().size)
        assertEquals(all.first(), links.open(home, node))
        assertTrue(all.all { it.isImmutable })
    }

    @Test
    fun `opens the activity of the app`() {
        assertEquals(MainActivity::class.java.name, intentOf(links.open(home, node)).component?.className)
        assertNotEquals(Intent.ACTION_VIEW, intentOf(links.open(home, node)).action)
    }

    @Test
    fun `a start from the recent apps or with another intent opens no notification`() {
        val intent = intentOf(links.open(home, node))

        assertNull(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY).notificationTarget())
        assertNull(Intent(intent).setAction(Intent.ACTION_MAIN).notificationTarget())
    }

    private fun screenOf(link: PendingIntent) = intentOf(link).notificationTarget()?.screen

    private fun intentOf(link: PendingIntent): Intent = shadowOf(link).savedIntent
}
