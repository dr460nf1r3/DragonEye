package org.dr460nf1r3.dragoneye.navigation

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator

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

    /** Closes what is open and shows the last of the [screens]. Back then leads through the others. */
    fun show(screens: List<NavKey>) {
        switchTo(screens.first())
        screens.drop(1).forEach(::open)
    }
}
