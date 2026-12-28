package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

/** The names from the first level to the call that has the whole width, and to the selected one. Empty for none. */
internal data class FlameChoice(
    val focus: List<String> = emptyList(),
    val selected: List<String> = emptyList(),
)
