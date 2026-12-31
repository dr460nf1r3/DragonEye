package org.dr460nf1r3.dragoneye.shell

import androidx.navigation3.runtime.NavKey

/**
 * A [screen] of the owner with this [number], or of all owners if it [isShared]. It is only for the display and never
 * in the back stack.
 */
internal data class OwnedKey(
    val screen: NavKey,
    val number: Int,
    val isShared: Boolean = false,
) {
    /** Two owners never have the same text. */
    val owner: String get() = if (isShared) "all $number" else "$number"
}
