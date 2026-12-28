package org.dr460nf1r3.dragoneye.shell

import androidx.navigation3.runtime.NavKey

/** A [screen] with queries for the owner with this [number]. It is only for the display and never in the back stack. */
internal data class OwnedKey(
    val screen: NavKey,
    val number: Int,
) : NavKey
