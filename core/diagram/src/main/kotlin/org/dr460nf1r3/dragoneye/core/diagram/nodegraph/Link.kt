package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

/** An edge from the node at one place in the list to the one at another place. */
internal data class Link(
    val source: Int,
    val target: Int,
)
