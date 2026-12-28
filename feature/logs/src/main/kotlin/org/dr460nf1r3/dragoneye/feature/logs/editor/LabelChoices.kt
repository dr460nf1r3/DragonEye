package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError

/** What Loki has for one step of the choice of a label. */
@Immutable
internal data class LabelChoices(
    /** Null for the names of all labels, or else the label whose values the [entries] are. */
    val label: String? = null,
    /** Null while Loki has not answered. */
    val entries: List<String>? = null,
    val error: StackError? = null,
)
