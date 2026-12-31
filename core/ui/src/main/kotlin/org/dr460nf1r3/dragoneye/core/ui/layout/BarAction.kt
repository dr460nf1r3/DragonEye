package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

/** What a [ScreenTopBar] can show as an icon, or as an entry of its menu if it has no space for the icon. */
@Immutable
public sealed interface BarAction {
    public val label: String

    @get:DrawableRes
    public val icon: Int

    /** With [isLeavingSpace], the icon is only there if there is also a place for the assistant, even without one. */
    @Immutable
    public data class Button(
        override val label: String,
        @param:DrawableRes override val icon: Int,
        val onClick: () -> Unit,
        val isEnabled: Boolean = true,
        val isLeavingSpace: Boolean = false,
    ) : BarAction

    /** The menu of the bar has each of the [entries], with the label of the action above it. */
    @Immutable
    public data class Choice(
        override val label: String,
        @param:DrawableRes override val icon: Int,
        val entries: List<Menu.Entry>,
    ) : BarAction

    /** Shows the [text] below the icon or the menu. */
    @Immutable
    public data class Explanation(
        override val label: String,
        @param:DrawableRes override val icon: Int,
        val text: String,
    ) : BarAction

    @Immutable
    public data class Toggle(
        override val label: String,
        @param:DrawableRes override val icon: Int,
        val isOn: Boolean,
        val onChange: (Boolean) -> Unit,
    ) : BarAction
}
