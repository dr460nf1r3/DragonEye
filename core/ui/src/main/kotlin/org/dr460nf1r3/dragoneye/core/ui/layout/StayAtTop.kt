package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect

/**
 * Shows a new first row. A list with keys keeps its place when a row comes in above it, so the row would not be
 * visible.
 */
@Composable
public fun StayAtTop(
    scroll: LazyListState,
    firstKey: Any?,
) {
    SideEffect(firstKey) {
        if (scroll.firstVisibleItemIndex == 0 && scroll.firstVisibleItemScrollOffset == 0) {
            scroll.requestScrollToItem(0)
        }
    }
}
