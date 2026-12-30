package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.runtime.Immutable

/**
 * A choice in a [ScreenTopBar], next to its actions. The [text] is what the user has chosen, and TalkBack reads all of
 * it. The [clickLabel] says what a tap does.
 */
@Immutable
public data class BarMenu(
    val text: String,
    val clickLabel: String,
    val menu: Menu,
)
