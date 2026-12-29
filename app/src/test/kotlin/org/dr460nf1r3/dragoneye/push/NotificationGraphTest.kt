package org.dr460nf1r3.dragoneye.push

import android.Manifest
import android.app.NotificationManager
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.app.NotificationCompat
import androidx.work.WorkInfo
import androidx.work.WorkManager
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.MainActivity
import org.dr460nf1r3.dragoneye.RealScreens
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.push.work.NotificationWork
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Instant
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The notifications with the real object graph and the real start of the process. */
@RunWith(RobolectricTestRunner::class)
class NotificationGraphTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app by lazy { RealScreens(compose) }
    private val work by lazy { EntryPointAccessors.fromApplication<NotificationWork>(compose.activity.application) }

    private val manager by lazy { compose.activity.getSystemService(NotificationManager::class.java) }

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

        compose.waitFor("the profile has no channels") {
            manager.notificationChannelGroups.any { it.name == "Home" }
        }
        compose.waitFor("the registration is not repeated") {
            val works = WorkManager.getInstance(compose.activity).getWorkInfosForUniqueWorkFlow("registration")
            runBlocking { works.first() }.any { it.state == WorkInfo.State.ENQUEUED }
        }
    }

    @Test
    fun `another Grafana takes the alerts of the old one away`() =
        losesItsAlertsBy { save(it.copy(grafanaUrl = "https://other.example.org")) }

    @Test
    fun `a deleted profile takes its alerts away`() = losesItsAlertsBy { delete(it.id) }

    private fun losesItsAlertsBy(event: suspend ProfileStore.(Profile) -> Unit) {
        app.addProfile()
        shadowOf(compose.activity.application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val profile = runBlocking { work.profiles().profiles.first() }.single()
        val shown = mapOf(NotificationKey("disk") to mapOf(Fingerprint("a") to Instant.EPOCH))
        val silences = mapOf(SilenceId("one") to Instant.EPOCH)
        val alert = NotificationCompat.Builder(compose.activity, "alerts").setSmallIcon(Icons.drawable.ui_eye).build()
        manager.notify("${profile.id.value}/disk", 1, alert)

        runBlocking {
            work.store().updateState(profile.id) { it.copy(shown = shown, silences = silences) }
            work.profiles().event(profile)
        }

        compose.waitFor("the alert is still shown") { manager.activeNotifications.isEmpty() }
        compose.waitFor("the state still names the alert or the silence") { hasForgottenTheAlertsOf(profile) }
    }

    private fun hasForgottenTheAlertsOf(profile: Profile): Boolean {
        val state = runBlocking { work.store().state(profile.id).first() }
        return state.shown.isEmpty() && state.silences.isEmpty()
    }

    @Test
    fun `the workers and the push services share one notifier of each kind and one registrar`() {
        val other = EntryPointAccessors.fromApplication<NotificationWork>(compose.activity.application)

        assertEquals(work.notifier(), other.notifier())
        assertEquals(work.silences(), other.silences())
        assertEquals(work.registrar(), other.registrar())
    }
}
