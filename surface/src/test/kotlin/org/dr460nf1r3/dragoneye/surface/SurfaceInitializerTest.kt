package org.dr460nf1r3.dragoneye.surface

import androidx.startup.InitializationProvider
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.core.surface.choose
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(application = SurfaceApplication::class)
class SurfaceInitializerTest {
    /** The provider in the manifest starts it. Robolectric does not create the providers by itself. */
    @Test
    fun `the start of the process follows the surfaces`() {
        runBlocking { application.graph.surfaceStore().update { it.choose(1, WidgetChoice.Alerts(HOME.id)) } }

        Robolectric.setupContentProvider(InitializationProvider::class.java)

        val end = System.nanoTime() + Duration.ofSeconds(10).toNanos()
        while (!application.graph.surfaceWork().isRepeated && System.nanoTime() < end) Thread.sleep(10)

        assertTrue(application.graph.surfaceWork().isRepeated)
    }
}
