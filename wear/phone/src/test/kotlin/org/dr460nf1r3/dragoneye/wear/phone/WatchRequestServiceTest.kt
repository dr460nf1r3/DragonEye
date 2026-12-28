package org.dr460nf1r3.dragoneye.wear.phone

import android.content.Intent
import android.net.Uri
import com.google.android.gms.tasks.Task
import com.google.android.gms.wearable.MessageClient
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.wear.PHONE_CAPABILITY
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.Refusal
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.core.wear.WatchLock
import org.dr460nf1r3.dragoneye.core.wear.WatchPaths
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.groupOf
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private val REFRESH = WatchRequest.Refresh(SAMPLE_PROFILE.id)
private const val DISK = "00000000000000a1"
private val ACT =
    WatchRequest.Act(
        id = "1",
        profile = SAMPLE_PROFILE.id,
        alert = Fingerprint(DISK),
        action = NotificationAction.ACKNOWLEDGE,
        lock = WatchLock.UNLOCKED,
        sentAt = NOW,
    )

@RunWith(RobolectricTestRunner::class)
@Config(application = WatchedPhone::class)
class WatchRequestServiceTest {
    private val context = RuntimeEnvironment.getApplication() as WatchedPhone
    private val graph = context.graph

    @Test
    fun `a request of the watch gets its answer, and the new alerts are for the watch`() {
        assertEquals(PhoneReply.Answered(WatchAnswer.Refreshed(NOW)), PhoneReply.from(ask()?.result ?: ByteArray(0)))
        assertNotNull(runBlocking { graph.outlet.items()?.get(SAMPLE_PROFILE.id) })
    }

    /** The watch waits for the answer and not for the refresh that comes after it. */
    @Test
    fun `the answer to an action does not wait for the refresh`() {
        graph.server.alerts += groupOf(DISK).alerts
        var isRefreshing = false
        graph.whileReading = {
            if (graph.phone.silences.saved
                    .isNotEmpty()
            ) {
                isRefreshing = true
                awaitCancellation()
            }
        }

        val answer = ask(ACT)

        assertTrue("the alerts are not read again", isRefreshing)
        assertEquals(PhoneReply.Answered(WatchAnswer.Silenced), PhoneReply.from(answer?.result ?: ByteArray(0)))
    }

    @Test
    fun `a node without the watch app gets nothing and changes nothing`() {
        assertArrayEquals(ByteArray(0), ask(node = "stranger")?.result)
        assertArrayEquals(ByteArray(0), ask(WatchRequest.Refresh(), node = "stranger")?.result)

        graph.dataLayer.watches = null
        assertArrayEquals("unknown watches", ByteArray(0), ask()?.result)

        assertEquals(0, graph.reads)
    }

    @Test
    fun `an answer that fails ends the request and not the process`() {
        graph.whileReading = { error("a defect") }

        assertArrayEquals(ByteArray(0), ask()?.result)
    }

    @Test
    fun `other bytes get a refusal`() {
        val answer = ask(content = "{".encodeToByteArray())?.result

        assertEquals(
            PhoneReply.Answered(WatchAnswer.Refused(Refusal.INVALID)),
            PhoneReply.from(answer ?: ByteArray(0)),
        )
    }

    @Test
    fun `nobody answers an unknown path`() {
        assertNull(ask(path = "/other"))
        assertEquals(0, graph.reads)
    }

    /** Google Play services finds the service by this intent, so a wrong filter shows only on a real watch. */
    @Test
    fun `Android finds the service for the path of the request and for no other path`() {
        fun servicesFor(path: String) =
            context.packageManager
                .queryIntentServices(Intent(MessageClient.ACTION_REQUEST_RECEIVED, Uri.parse("wear://node$path")), 0)
                .map { it.serviceInfo.name }

        assertEquals(listOf(WatchRequestService::class.java.name), servicesFor(WatchPaths.REQUEST))
        assertTrue(servicesFor(WatchPaths.itemOf(SAMPLE_PROFILE.id)).isEmpty())
    }

    @Test
    fun `the watch finds the phone by its capability`() {
        val capabilities = context.resources.getStringArray(R.array.android_wear_capabilities)

        assertEquals(listOf(PHONE_CAPABILITY), capabilities.toList())
    }

    private fun ask(
        request: WatchRequest = REFRESH,
        content: ByteArray = request.toBytes(),
        node: String = WATCH,
        path: String = WatchPaths.REQUEST,
    ): Task<ByteArray>? = Robolectric.buildService(WatchRequestService::class.java).get().onRequest(node, path, content)
}
