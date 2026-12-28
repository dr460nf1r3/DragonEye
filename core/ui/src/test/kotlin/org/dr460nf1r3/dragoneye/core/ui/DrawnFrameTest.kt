package org.dr460nf1r3.dragoneye.core.ui

import android.graphics.HardwareRenderer
import android.graphics.PixelFormat
import android.graphics.RenderNode
import android.media.ImageReader
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val SIDE = 10

/** The rule `DrawEachFrame` of `testing:screens`, without which an image is empty at random. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DrawnFrameTest {
    private val images = ImageReader.newInstance(SIDE, SIDE, PixelFormat.RGBA_8888, 2)
    private val renderer =
        HardwareRenderer().apply {
            setContentRoot(RenderNode("content").apply { setPosition(0, 0, SIDE, SIDE) })
            setSurface(images.surface)
        }

    @Test
    fun `a frame of the test clock is drawn if the clock of the computer is behind it`() {
        val first = 10.seconds

        assertEquals(HardwareRenderer.SYNC_OK, draw(first))
        assertEquals(HardwareRenderer.SYNC_OK, draw(first - 15.milliseconds))
        assertEquals(HardwareRenderer.SYNC_OK, draw(first - 1.seconds))
    }

    private fun draw(time: Duration): Int {
        val status = renderer.createRenderRequest().setVsyncTime(time.inWholeNanoseconds).syncAndDraw()
        if (status == HardwareRenderer.SYNC_OK) images.acquireNextImage().close()
        return status
    }
}
