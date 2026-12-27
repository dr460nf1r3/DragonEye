package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.runtime.Immutable

/** What a [MenuButton] opens. */
@Immutable
public data class Menu(
    val entries: List<Entry>,
) {
    @Immutable
    public data class Entry(
        val label: String,
        val onClick: () -> Unit,
    )
}
