package org.dr460nf1r3.dragoneye.wear.app.action

import org.dr460nf1r3.dragoneye.core.wear.WatchLock

/** The screen lock of the watch at this moment. The phone decides what it permits. */
internal fun interface ScreenLock {
    fun state(): WatchLock
}
