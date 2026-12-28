package org.dr460nf1r3.dragoneye.navigation

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import org.dr460nf1r3.dragoneye.core.ui.navigation.LIST_SCREEN

/**
 * Uses the two panes of [listDetail] only if the list is there. Material also shows a detail in one half of the window
 * and leaves the other half empty, and the detail then has no back button.
 */
internal class DetailNextToList(
    private val listDetail: SceneStrategy<NavKey>,
) : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        val scene = with(listDetail) { calculateScene(entries) }
        return scene?.takeIf { panes -> panes.entries.any { LIST_SCREEN.keys.first() in it.metadata } }
    }
}
