package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.runtime.Immutable

/** The [choices] of a list with one [chosen] entry. */
@Immutable
internal data class Options<T>(
    val choices: List<Choice<T>>,
    val chosen: T,
)
