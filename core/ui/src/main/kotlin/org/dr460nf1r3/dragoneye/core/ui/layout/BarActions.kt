package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.runtime.Immutable

// With the assistant, and without the menu.
private const val MOST_ICONS = 3

/**
 * The actions of a [ScreenTopBar]. The [icons] start with the one that the user needs most, and the bar moves the last
 * ones into its menu if it has no space for them. They are there before the [entries], which only the menu has. The
 * [common] ones are a group of their own.
 *
 * Null is an action that the screen does not have yet. It keeps its place, so no icon moves when the content arrives.
 */
@Immutable
public data class BarActions(
    val icons: List<BarAction?> = emptyList(),
    val entries: List<Menu.Entry> = emptyList(),
    val common: List<Menu.Entry> = emptyList(),
)

/** How many icons a bar with the normal font has. A [BarMenu] takes the place of all except one. */
internal fun BarActions.limit(
    hasBarMenu: Boolean,
    hasAssistant: Boolean,
): Int {
    val most =
        when {
            hasBarMenu -> 1
            hasAssistant -> MOST_ICONS - 1
            else -> MOST_ICONS
        }
    val withSpace = minOf(a = most, b = MOST_ICONS - 1)
    val fitting =
        icons.withIndex().takeWhile { (index, action) ->
            val isLeavingSpace = (action as? BarAction.Button)?.isLeavingSpace == true
            index < if (isLeavingSpace) withSpace else most
        }
    return fitting.size
}

/** False if the bar has nothing for a menu next to the first icons, as many as are [shown]. */
internal fun BarActions.hasMenu(shown: Int): Boolean =
    entries.isNotEmpty() || common.isNotEmpty() || icons.drop(shown).any { it != null }
