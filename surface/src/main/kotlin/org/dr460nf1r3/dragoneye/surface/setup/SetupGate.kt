package org.dr460nf1r3.dragoneye.surface.setup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/** What the app gives to this module. The names of the profiles and the dashboards are only behind the app lock. */
@Stable
fun interface SetupGate {
    /** Composes the [content] when the app lock is off or the user opened it. */
    @Composable
    fun Guard(content: @Composable () -> Unit)
}
