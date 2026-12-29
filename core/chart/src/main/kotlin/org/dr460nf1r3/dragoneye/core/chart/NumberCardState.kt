package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.dr460nf1r3.dragoneye.core.ui.status.SeverityContainer

/** What the card around a [NumberPanel] has to know about its value. */
@Stable
public class NumberCardState {
    /** The colours of the whole card, or null for a card like all others. */
    public var container: SeverityContainer? by mutableStateOf(null)
        internal set
}
