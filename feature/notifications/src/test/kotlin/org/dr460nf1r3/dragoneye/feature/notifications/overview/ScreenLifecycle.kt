package org.dr460nf1r3.dragoneye.feature.notifications.overview

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry

/** Lets a test leave the screen and come back to it. */
internal class ScreenLifecycle : LifecycleOwner {
    override val lifecycle = LifecycleRegistry(this)
}
