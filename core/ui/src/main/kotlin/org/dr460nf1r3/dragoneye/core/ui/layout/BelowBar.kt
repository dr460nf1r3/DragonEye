package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo

/** Tells the bar above the page where its [state] is. The shared lists and columns of a screen already do this. */
public fun Modifier.belowBar(state: ScrollableState): Modifier = this then PageElement(state)

private data class PageElement(
    private val state: ScrollableState,
) : ModifierNodeElement<PageElement.PageNode>() {
    override fun create() = PageNode(state)

    override fun update(node: PageNode) = node.show(state)

    override fun InspectorInfo.inspectableProperties() {
        name = "belowBar"
    }

    class PageNode(
        private var state: ScrollableState,
    ) : Modifier.Node() {
        private var pages: SnapshotStateList<ScrollableState>? = null

        fun show(next: ScrollableState) {
            pages?.remove(state)
            pages?.add(next)
            state = next
        }

        override fun onAttach() {
            pages = pagesOfBar()
            pages?.add(state)
        }

        override fun onDetach() {
            pages?.remove(state)
            pages = null
        }
    }
}
