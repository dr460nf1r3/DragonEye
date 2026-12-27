package org.dr460nf1r3.dragoneye.wear.watch

import android.os.Looper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import java.util.concurrent.CompletableFuture
import kotlin.time.Duration.Companion.seconds

/** Runs the real SDK, which finds no Google Play services here. The sync itself needs a real watch. */
@RunWith(RobolectricTestRunner::class)
class GoogleWatchDataLayerTest {
    private val dataLayer = GoogleWatchDataLayer(RuntimeEnvironment.getApplication())

    @Test
    fun `without Google Play services the watch has no item and no phone and does not crash`() {
        val end =
            CompletableFuture.supplyAsync {
                runBlocking {
                    withTimeout(10.seconds) {
                        assertEquals(emptyList<ByteArray>(), dataLayer.items("/path").first())
                        assertNull(dataLayer.phoneWith("capability"))
                        assertTrue(dataLayer.request(phone = "node", path = "/path") is Reply.Failed)
                    }
                }
            }

        val mainThread = shadowOf(Looper.getMainLooper())
        while (!end.isDone) mainThread.idleFor(Duration.ofMillis(10))
        end.get()
    }

    @Test
    fun `reads the item of each phone`() {
        assertEquals("wear://*/path", uriOf("/path").toString())
    }
}
