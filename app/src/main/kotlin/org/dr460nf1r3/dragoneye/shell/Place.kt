package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Immutable
import androidx.navigation3.runtime.NavKey

/** The top-level [destination] that the user came from, and if no other screen is above it. */
@Immutable
internal data class Place(
    val destination: NavKey?,
    val isOnTop: Boolean,
)

internal fun Destinations.placeIn(backStack: List<NavKey>): Place {
    val keys = all.map { it.key }
    return Place(destination = backStack.lastOrNull { it in keys }, isOnTop = backStack.lastOrNull() in keys)
}
