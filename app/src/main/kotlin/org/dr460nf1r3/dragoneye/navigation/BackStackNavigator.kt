package org.dr460nf1r3.dragoneye.navigation

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.core.ui.navigation.QueryScreenKey
import org.dr460nf1r3.dragoneye.link.LinkedScreens

/** Changes the [backStack], which always keeps its first screen. */
internal class BackStackNavigator(
    private val backStack: MutableList<NavKey>,
) : Navigator {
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

    /** Takes the queries out of the screens. Two that are then the same become one, in the place of the upper one. */
    fun emptyQueries() {
        val screens = backStack.map { if (it is QueryScreenKey) it.empty else it }
        val kept = screens.filterIndexed { place, key -> key !is QueryScreenKey || screens.lastIndexOf(key) == place }
        backStack.clear()
        backStack += kept
    }

    /** Shows the last screen of the [link]. Back then leads through the others. */
    fun follow(link: LinkedScreens) {
        if (!link.isAbove) switchTo(link.screens.first())
        link.screens.forEach(::open)
    }
}
