package org.dr460nf1r3.dragoneye.navigation

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.link.LinkedScreens

/** Changes the [backStack], which always keeps its first screen. */
internal class BackStackNavigator(
    private val backStack: MutableList<NavKey>,
) : Navigator {
    val visible: NavKey? get() = backStack.lastOrNull()

    /** Two fast taps on the same row open one screen. */
    override fun open(key: NavKey) {
        if (backStack.lastOrNull() != key) backStack += key
    }

    override fun back() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    /** Shows a top-level destination. Back then leads to the first screen, and from there out of the app. */
    fun switchTo(key: NavKey) {
        val rest = backStack.subList(fromIndex = 1, toIndex = backStack.size)
        rest.clear()
        open(key)
    }

    /** Closes all screens above the first one, except those that [isKept]. */
    fun reset(isKept: (NavKey) -> Boolean = { false }) {
        for (index in backStack.lastIndex downTo 1) {
            if (!isKept(backStack[index])) backStack.removeAt(index)
        }
    }

    /** Shows the last screen of the [link]. Back then leads through the others. */
    fun follow(link: LinkedScreens) {
        if (!link.isAbove) switchTo(link.screens.first())
        link.screens.forEach(::open)
    }
}
