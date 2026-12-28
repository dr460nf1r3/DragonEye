package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** What a [MenuButton] opens. */
@Immutable
public data class Menu(
    val entries: List<Entry>,
) {
    @Immutable
    public data class Entry(
        val label: String,
        val mark: Mark? = null,
        val onClick: () -> Unit,
    )

    /** Says that something behind the entry needs a look. The [description] is for TalkBack. */
    @Immutable
    public data class Mark(
        val severity: Severity,
        val description: String,
    )
}
