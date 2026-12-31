package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.look.Severity

/**
 * The entries of a [MenuAnchor] in their [groups]. If the user can choose several entries ([isMulti]), the menu stays
 * open after a tap.
 */
@Immutable
public data class Menu(
    val groups: List<List<Entry>>,
    val isMulti: Boolean = false,
) {
    /** A group without entries is left out. */
    public constructor(vararg groups: List<Entry>) : this(groups.filter { it.isNotEmpty() })

    /**
     * The entry is a choice if [isChosen] is not null, and otherwise it does something. The [detail] is a second line
     * below the label. An entry that is not [isEnabled] is grey and does nothing. An entry without an
     * [onClick] is a text and no button.
     */
    @Immutable
    public data class Entry(
        val label: String,
        val onClick: (() -> Unit)?,
        val mark: Mark? = null,
        @param:DrawableRes val icon: Int? = null,
        val isChosen: Boolean? = null,
        val detail: String? = null,
        val isEnabled: Boolean = true,
    )

    /** Says that something behind the entry needs a look. The [description] is for TalkBack. */
    @Immutable
    public data class Mark(
        val severity: Severity,
        val description: String,
    )
}
