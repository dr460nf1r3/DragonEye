package org.dr460nf1r3.dragoneye.feature.logs.editor

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher

/** Asks for the names of the labels, or for the values if there is a label. The others are the rest of the selector. */
internal fun interface AskLabels {
    operator fun invoke(
        label: String?,
        others: List<LabelMatcher>,
    )
}
