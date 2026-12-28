package org.dr460nf1r3.dragoneye.testing.screens

import android.graphics.HardwareRenderer
import org.robolectric.annotation.ClassName
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowNativeHardwareRenderer
import org.robolectric.util.ReflectionHelpers

private const val DRAW = "syncAndDrawFrame"

/**
 * Draws each frame of a test, also one that the renderer regards as late.
 *
 * The renderer drops a frame that is not at least 2 ms after the last one. With Robolectric 4.18, the time of a frame
 * can be 15 ms behind the clock of the computer. If the content is composed faster than that, its frame is before the
 * empty frame of the activity. Robolectric only forces a frame at a distance of less than 2 ms, so the window stays
 * empty and its image is transparent.
 */
@Implements(value = HardwareRenderer::class, minSdk = 29, callNativeMethodsByDefault = true)
class DrawEachFrame : ShadowNativeHardwareRenderer() {
    // The type of the times is hidden in the SDK, so the method of the parent has no name here.
    private val draw =
        ShadowNativeHardwareRenderer::class.java.declaredMethods
            .single { it.name == DRAW }
            .apply { isAccessible = true }

    @Implementation
    fun syncAndDrawFrame(
        @ClassName("android.graphics.FrameInfo") times: Any,
    ): Int {
        val renderer = ReflectionHelpers.getField<HardwareRenderer>(this, "realHardwareRenderer")
        ReflectionHelpers.callInstanceMethod<Unit>(renderer, "forceDrawNextFrame")
        return draw.invoke(this, times) as Int
    }
}
