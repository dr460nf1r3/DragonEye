package org.dr460nf1r3.dragoneye.core.surface

import java.time.Duration

/** The work that runs while the app is closed. */
public interface SurfaceWork {
    /** Repeats the refresh, or stops it when no surface needs it. */
    public suspend fun repeat(isNeeded: Boolean)

    public suspend fun refreshNow()

    /** Draws the widgets one more time after the [wait], also without a network. Only the last call counts. */
    public suspend fun redrawAfter(wait: Duration)
}
