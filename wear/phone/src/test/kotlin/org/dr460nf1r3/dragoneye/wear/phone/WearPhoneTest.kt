package org.dr460nf1r3.dragoneye.wear.phone

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.gms.tasks.Task
import com.google.android.gms.wearable.MessageClient
import dagger.hilt.internal.GeneratedComponent
import dagger.hilt.internal.GeneratedComponentManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.withTimeout
import org.dr460nf1r3.dragoneye.core.wear.PHONE_CAPABILITY
import org.dr460nf1r3.dragoneye.core.wear.SyncProof
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

private val NOW = Instant.parse("2026-12-27T12:30:05Z")

@RunWith(RobolectricTestRunner::class)
@Config(application = WearPhoneTest.WatchedPhone::class)
class WearPhoneTest {
    private val phone = RuntimeEnvironment.getApplication() as WatchedPhone
    private val dataLayer = FakePhoneDataLayer()

    /** Each call of `writer` gives a new object, as after the end of the process. */
    @OptIn(ExperimentalCoroutinesApi::class)
    @Before
    fun connectTheParts() {
        val scope = WearScope(UnconfinedTestDispatcher())
        phone.graph =
            object : GeneratedComponent, WearObjects {
                override fun writer() = ProofWriter(phone, dataLayer, Clock.fixed(NOW, ZoneOffset.UTC))

                override fun scope() = scope
            }
    }

    @Test
    fun `a request of the watch writes the next data item and answers with its content`() {
        val answers = List(2) { ask(SyncProof.REQUEST_PATH)?.result }

        val expected = listOf(SyncProof(count = 1, NOW), SyncProof(count = 2, NOW))
        assertEquals(expected, answers.map { SyncProof.decode(it ?: ByteArray(0)) })
        assertEquals(expected.map { SyncProof.ITEM_PATH to it }, dataLayer.items)
    }

    @Test
    fun `the answer is empty if Google Play services did not take the data item`() {
        dataLayer.isAvailable = false

        assertArrayEquals(ByteArray(0), ask(SyncProof.REQUEST_PATH)?.result)
    }

    @Test
    fun `nobody answers an unknown path`() {
        assertNull(ask("/other"))
        assertEquals(emptyList<Any>(), dataLayer.items)
    }

    @Test
    fun `each opening of the app writes a data item`() {
        ProofAtOpening().create(phone)
        val process = ProcessLifecycleOwner.get().lifecycle as LifecycleRegistry

        repeat(2) {
            process.handleLifecycleEvent(Lifecycle.Event.ON_START)
            process.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }

        assertEquals(listOf(1, 2), dataLayer.items.map { (_, proof) -> proof?.count })
    }

    /** Google Play services finds the service by this intent, so a wrong filter shows only on a real watch. */
    @Test
    fun `Android finds the service for the path of the request and for no other path`() {
        fun servicesFor(path: String) =
            phone.packageManager
                .queryIntentServices(Intent(MessageClient.ACTION_REQUEST_RECEIVED, Uri.parse("wear://node$path")), 0)
                .map { it.serviceInfo.name }

        assertEquals(listOf(WatchRequestService::class.java.name), servicesFor(SyncProof.REQUEST_PATH))
        assertEquals(emptyList<String>(), servicesFor(SyncProof.ITEM_PATH))
    }

    @Test
    fun `the watch finds the phone by its capability`() {
        val capabilities = phone.resources.getStringArray(R.array.android_wear_capabilities)

        assertEquals(listOf(PHONE_CAPABILITY), capabilities.toList())
    }

    @Test
    fun `the data item does not wait for a better time`() {
        val item = urgentItem(SyncProof.ITEM_PATH, byteArrayOf(1))

        assertTrue(item.isUrgent)
        assertEquals(SyncProof.ITEM_PATH, item.uri.path)
        assertArrayEquals(byteArrayOf(1), item.data)
    }

    /** The SDK also needs the main thread, which is the one of the test. */
    @Test
    fun `a phone without Google Play services takes no data item and does not crash`() {
        val put =
            CompletableFuture.supplyAsync {
                runBlocking {
                    withTimeout(10.seconds) { GooglePhoneDataLayer(phone).put(SyncProof.ITEM_PATH, byteArrayOf(1)) }
                }
            }

        while (!put.isDone) shadowOf(phone.mainLooper).idleFor(10, TimeUnit.MILLISECONDS)
        assertFalse(put.get())
    }

    private fun ask(path: String): Task<ByteArray>? =
        Robolectric.buildService(WatchRequestService::class.java).get().onRequest("node", path, ByteArray(0))

    /** Takes the place of the application with Hilt. */
    internal class WatchedPhone :
        Application(),
        GeneratedComponentManager<Any> {
        var graph: Any = Unit

        override fun generatedComponent() = graph
    }
}
