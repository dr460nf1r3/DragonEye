package org.dr460nf1r3.dragoneye

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri
import androidx.startup.InitializationProvider
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.wear.Debts
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.Refusal
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.core.wear.WatchLock
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.core.wear.WatchRequests
import org.dr460nf1r3.dragoneye.push.work.NotificationWork
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.Clock

private const val MODULE = "org.dr460nf1r3.dragoneye.wear.phone"
private val HOME = SAMPLE_PROFILE.copy(alertmanagerUid = "alerts")

/** The watch in the real object graph and the real manifest of the app. */
@RunWith(RobolectricTestRunner::class)
class WatchGraphTest {
    private val application = RuntimeEnvironment.getApplication()

    @Before
    fun addProfile() {
        runBlocking { profiles().save(HOME) }
    }

    @Test
    fun `a request reads the alerts with the login of the app`() {
        assertEquals(WatchAnswer.Failed(ReadProblem.SIGNED_OUT), answer(requests(), WatchRequest.Refresh(HOME.id)))
    }

    /** Google Play services can start the service again for each message. */
    @Test
    fun `an action that arrives two times is known the second time`() {
        val first = requests()
        val second = requests()
        assertNotSame(first, second)
        val clock = first.part("actions").part("clock") as Clock
        val action =
            WatchRequest.Act(
                id = "1",
                profile = HOME.id,
                alert = Fingerprint("00000000000000a1"),
                action = NotificationAction.ACKNOWLEDGE,
                lock = WatchLock.UNLOCKED,
                sentAt = clock.instant(),
            )

        assertEquals(WatchAnswer.Failed(ReadProblem.SIGNED_OUT), answer(first, action))
        assertEquals(WatchAnswer.Refused(Refusal.INVALID), answer(second, action))
    }

    /** Without a watch nobody can see the difference, and the watch would never get an alert. */
    @Test
    fun `each reader of the alerts tells the publisher that also gets the requests`() {
        val refresh = requests().part("refresh")
        val observers = refresh.part("source").part("observers") as Set<*>

        assertTrue("$observers", observers.any { it === refresh.part("publisher") })
    }

    /** There are no Google Play services here, so the items keep the profile as a debt. */
    @Test
    fun `the items of the publisher lose their content with the Grafana of the profile`() {
        val items = requests().part("refresh").part("publisher").part("items")
        val debts = items.part("debts") as StateFlow<*>
        assertEquals(Debts(), debts.value)

        runBlocking { profiles().save(HOME.copy(grafanaUrl = "https://other.example.org")) }

        assertEquals(Debts(removals = mapOf(HOME.id to null)), debts.value)
    }

    @Test
    fun `the process starts the link to the watch`() {
        val provider = ComponentName(application, InitializationProvider::class.java)
        val starts = application.packageManager.getProviderInfo(provider, PackageManager.GET_META_DATA).metaData

        assertNotNull(starts.getString("$MODULE.WatchInitializer"))
    }

    @Test
    fun `the address of the watch opens the activity`() {
        val address = PhoneTarget(HOME.id, alert = null).toUri().toUri()
        val view = Intent(Intent.ACTION_VIEW, address).addCategory(Intent.CATEGORY_BROWSABLE)

        val activity = application.packageManager.resolveActivity(view, 0)?.activityInfo

        assertEquals(MainActivity::class.java.name, activity?.name)
    }

    private fun profiles() = EntryPointAccessors.fromApplication<NotificationWork>(application).profiles()

    // The app has no code for the watch, so the entry point stays internal in its module.
    private fun requests(): WatchRequests {
        val graph = Class.forName("$MODULE.WearObjects")
        return graph.getMethod("requests").invoke(EntryPointAccessors.fromApplication(application, graph))
            as WatchRequests
    }

    private fun answer(
        requests: WatchRequests,
        request: WatchRequest,
    ): WatchAnswer? {
        val replies = mutableListOf<PhoneReply>()
        runBlocking { requests.answer(request.toBytes()) { replies += PhoneReply.from(it) } }
        return (replies.single() as? PhoneReply.Answered)?.answer
    }

    private fun Any.part(name: String): Any {
        val field = javaClass.getDeclaredField(name).apply { isAccessible = true }
        return checkNotNull(field.get(this))
    }
}
