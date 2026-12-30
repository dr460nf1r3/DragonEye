package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect

/**
 * Shows a new first row, which has the [place] after the items above the rows. A list with keys keeps its place when a
 * row comes in above it, so the row would not be visible. While an item above the rows is visible, the list needs no
 * help.
 */
@Composable
public fun StayAtTop(
    scroll: LazyListState,
    firstKey: Any?,
    place: Int = 0,
) {
    SideEffect(firstKey) {
        if (scroll.firstVisibleItemIndex == place && scroll.firstVisibleItemScrollOffset == 0) {
            scroll.requestScrollToItem(place)
        }
    }
}
