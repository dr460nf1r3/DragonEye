package org.dr460nf1r3.dragoneye.wear.watch

import android.content.Intent
import android.os.Looper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    fun `without Google Play services the watch knows nothing and does not crash`() {
        val end =
            CompletableFuture.supplyAsync {
                runBlocking {
                    withTimeout(10.seconds) {
                        assertEquals(Unit, dataLayer.changes("/path").first())
                        assertNull("a failed read is not an empty one", dataLayer.items("/path"))
                        assertNull(dataLayer.phoneWith("capability"))
                        assertFalse("nobody knows if the app is gone", dataLayer.isGone("capability"))
                        assertNull(dataLayer.request(phone = "node", path = "/path", content = ByteArray(0)))
                        assertFalse(dataLayer.open(phone = "node", uri = "scheme://host"))
                        dataLayer.delete("/path")
                    }
                }
            }

        val mainThread = shadowOf(Looper.getMainLooper())
        while (!end.isDone) mainThread.idleFor(Duration.ofMillis(10))
        end.get()
    }

    @Test
    fun `reads the items of each phone`() {
        assertEquals("wear://*/path", uriOf("/path").toString())
    }

    /** Wear OS only forwards an intent of this kind. */
    @Test
    fun `the phone gets an intent that Wear OS forwards`() {
        val intent = intentFor("scheme://host/profile")

        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(setOf(Intent.CATEGORY_BROWSABLE), intent.categories)
        assertEquals("scheme://host/profile", intent.dataString)
    }
}
