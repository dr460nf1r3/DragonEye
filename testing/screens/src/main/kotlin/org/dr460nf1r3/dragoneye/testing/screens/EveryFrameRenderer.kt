package org.dr460nf1r3.dragoneye.testing.screens

import android.view.View
import org.robolectric.annotation.ClassName
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.annotation.RealObject
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowNativeHardwareRenderer
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter.from

private const val RENDERER = "android.view.ThreadedRenderer"
private const val ATTACHMENT = "android.view.View\$AttachInfo"
private const val CALLBACKS = "android.view.ThreadedRenderer\$DrawCallbacks"

/**
 * Draws each frame of a window. The native renderer can drop a frame that it takes for a repetition of the last one. An
 * image is the last frame of the window, so it was sometimes the empty first frame. `robolectric.properties` sets this
 * class for each module that has this one in its tests.
 */
@Implements(className = RENDERER, isInAndroidSdk = false)
class EveryFrameRenderer : ShadowNativeHardwareRenderer() {
    @RealObject
    private lateinit var renderer: Any

    @Implementation
    protected fun draw(
        view: View,
        @ClassName(ATTACHMENT) attachment: Any,
        @ClassName(CALLBACKS) callbacks: Any,
    ) {
        ReflectionHelpers.callInstanceMethod<Any?>(renderer, "forceDrawNextFrame")
        Shadow.directlyOn<Any?>(
            renderer,
            RENDERER,
            "draw",
            from(View::class.java, view),
            from(Class.forName(ATTACHMENT), attachment),
            from(Class.forName(CALLBACKS), callbacks),
        )
    }
}
