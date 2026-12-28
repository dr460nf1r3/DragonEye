package org.dr460nf1r3.dragoneye.core.ui.matcher

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher

/** A list of matchers that Compose can compare, so a screen does not draw the same list again. */
@Immutable
public data class Matchers(
    val items: List<LabelMatcher>,
)
