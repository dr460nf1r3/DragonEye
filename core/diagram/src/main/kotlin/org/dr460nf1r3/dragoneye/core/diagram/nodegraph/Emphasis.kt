package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

/** How a node or an edge looks next to the selected one. */
internal enum class Emphasis(
    val alpha: Float,
) {
    SELECTED(alpha = 1f),
    NEAR(alpha = 1f),
    FAR(alpha = 0.35f),
}
