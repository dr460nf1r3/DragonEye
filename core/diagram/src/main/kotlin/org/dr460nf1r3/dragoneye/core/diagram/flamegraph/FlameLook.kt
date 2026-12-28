package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.runtime.Immutable

/** What the user chose for a flame graph. The [focus] is the call that has the whole width. */
@Immutable
internal data class FlameLook(
    val colors: FlameColors = FlameColors.PACKAGE,
    val focus: Int? = null,
    val selected: Int? = null,
)
