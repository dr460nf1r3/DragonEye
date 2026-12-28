package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.runtime.Immutable

/** The [choices] of a list with one [chosen] entry. */
@Immutable
public data class Options<T>(
    public val choices: List<Choice<T>>,
    public val chosen: T,
)
