package org.dr460nf1r3.dragoneye.push

import android.app.Instrumentation
import android.app.NotificationManager
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.work.WorkInfo
import androidx.work.WorkManager
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.MainActivity
import org.dr460nf1r3.dragoneye.RealScreens
import org.dr460nf1r3.dragoneye.push.work.NotificationWork
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The notifications with the real object graph and the real start of the process. */
@RunWith(RobolectricTestRunner::class)
class NotificationGraphTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app by lazy { RealScreens(compose) }
    private val work by lazy { EntryPointAccessors.fromApplication<NotificationWork>(compose.activity.application) }

    @Test
    fun `the settings lead to the notifications`() {
        app.addProfile()
        app.goBack()

        compose.onNodeWithText("Alerts on this phone").performScrollTo().performClick()

        app.waitFor(hasText("No Alertmanager"), "the settings of the notifications do not open")
    }

    @Test
    fun `a new profile gets its channels, and the registration is repeated`() {
        app.addProfile()

        val manager = compose.activity.getSystemService(NotificationManager::class.java)
        compose.waitUntil("the profile has no channels", 10_000) {
            manager.notificationChannelGroups.any { it.name == "Home" }
        }
        compose.waitUntil("the registration is not repeated", 10_000) {
            val works = WorkManager.getInstance(compose.activity).getWorkInfosForUniqueWorkFlow("registration")
            runBlocking { works.first() }.any { it.state == WorkInfo.State.ENQUEUED }
        }
    }

    @Test
    fun `a touch on a notification opens the alerts of its profile`() {
        app.addProfile()
        val profile =
            runBlocking {
                work
                    .profiles()
                    .profiles
                    .first()
                    .single()
            }
        val link = NotificationTarget(profile.id, mapOf("job" to "node")).toIntent(compose.activity)

        compose.runOnUiThread { Instrumentation().callActivityOnNewIntent(compose.activity, link) }

        app.waitFor(hasText("No Alertmanager"), "the alerts do not open")
    }

    @Test
    fun `the workers and the push services share one notifier and one registrar`() {
        val other = EntryPointAccessors.fromApplication<NotificationWork>(compose.activity.application)

        assertEquals(work.notifier(), other.notifier())
        assertEquals(work.registrar(), other.registrar())
    }
}
