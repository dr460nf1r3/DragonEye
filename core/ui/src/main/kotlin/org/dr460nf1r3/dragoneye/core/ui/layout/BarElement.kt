package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.findNearestAncestor
import androidx.compose.ui.platform.InspectorInfo

/** Makes the [pages] of a bar available to the pages below it. */
internal data class BarElement(
    private val pages: SnapshotStateList<ScrollableState>,
) : ModifierNodeElement<BarElement.BarNode>() {
    override fun create() = BarNode(pages)

    override fun update(node: BarNode) {
        node.pages = pages
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "barScroll"
    }

    class BarNode(
        var pages: SnapshotStateList<ScrollableState>,
    ) : Modifier.Node(),
        TraversableNode {
        override val traverseKey: Any get() = Key
    }

    companion object Key
}

/** The pages of the bar above this node, or null if its screen has none that changes. */
internal fun DelegatableNode.pagesOfBar(): SnapshotStateList<ScrollableState>? =
    (findNearestAncestor(BarElement.Key) as? BarElement.BarNode)?.pages
