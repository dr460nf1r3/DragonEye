package org.dr460nf1r3.dragoneye.core.surface

/** One surface at one moment. The [profile] is its name, or null if the place must not show it. */
public data class SurfaceScene<out T>(
    val profile: String?,
    val content: SurfaceContent<T>,
    /** What a tap opens. Null opens the app as its icon does. */
    val destination: SurfaceDestination?,
)
