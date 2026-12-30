package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu

/**
 * The part of a [BarSplitButton] that opens the [menu]. It shows the chosen [value], and TalkBack reads the [name] with
 * the [state].
 */
@Immutable
public data class BarChoice(
    val name: String,
    val value: String,
    val menu: Menu,
    val state: String = value,
    val isEnabled: Boolean = true,
)
