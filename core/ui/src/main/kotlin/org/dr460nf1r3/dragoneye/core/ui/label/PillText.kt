package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.literalOf

/** The bold [value] of a [Pill], for example a tag. A label has its [name] with the sign before it. */
@Immutable
public data class PillText(
    val value: String,
    val name: String = "",
)

/** A value that nobody would see, or that has a line break, is in quotation marks. */
public fun LabelMatcher.toPillText(): PillText {
    val isHidden = value.isEmpty() || value != value.trim() || '\n' in value
    return PillText(value = if (isHidden) literalOf(value) else value, name = "$name ${operation.symbol} ")
}
