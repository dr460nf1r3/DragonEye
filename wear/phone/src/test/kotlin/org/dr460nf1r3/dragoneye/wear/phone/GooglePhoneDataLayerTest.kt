package org.dr460nf1r3.dragoneye.wear.phone

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
@Config(application = WatchedPhone::class)
class GooglePhoneDataLayerTest {
    private val phone = RuntimeEnvironment.getApplication()
    private val dataLayer = GooglePhoneDataLayer(phone)

    @Test
    fun `the data item does not wait for a better time`() {
        val item = urgentItem("/alerts/home", byteArrayOf(1))

        assertTrue(item.isUrgent)
        assertEquals("/alerts/home", item.uri.path)
        assertArrayEquals(byteArrayOf(1), item.data)
    }

    @Test
    fun `an address has the node, so it means the items of this node only`() {
        assertEquals("wear://1a2b/alerts/home", addressOf(node = "1a2b", path = "/alerts/home").toString())
    }

    /** The app must work without Google Play services, also in the flavor for them. */
    @Test
    fun `a phone without Google Play services has nothing and does not crash`() {
        assertFalse(answerOf { put("/alerts/home", byteArrayOf(1)) })
        assertNull(answerOf { watches() })
        assertNull(answerOf { ownNode() })
        assertEquals(emptyMap<String, ByteArray>(), answerOf { items(node = "1a2b", prefix = "/alerts/") })
        answerOf { delete(node = "1a2b", path = "/alerts/home") }
    }

    @Test
    fun `the first question about the watches does not wait for a change`() {
        assertEquals(Unit, answerOf { watchChanges.first() })
    }

    // The SDK also needs the main thread, which is the one of the test.
    private fun <T> answerOf(question: suspend GooglePhoneDataLayer.() -> T): T {
        val answer = CompletableFuture.supplyAsync { runBlocking { withTimeout(10.seconds) { dataLayer.question() } } }
        while (!answer.isDone) shadowOf(phone.mainLooper).idleFor(10, TimeUnit.MILLISECONDS)
        return answer.get()
    }
}
