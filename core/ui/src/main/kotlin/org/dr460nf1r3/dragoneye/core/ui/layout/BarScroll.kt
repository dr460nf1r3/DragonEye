package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll

/**
 * What a [ScreenTopBar] knows about the pages below it. Each page says itself where it is. The scroll behaviours of
 * Material add up the distances of all swipes instead, so a pull to refresh or a list that gets shorter leaves the bar
 * in the wrong colour.
 */
@Stable
public class BarScroll internal constructor(
    internal val pages: SnapshotStateList<ScrollableState>,
    internal val behavior: TopAppBarScrollBehavior?,
) {
    internal val isOverContent: Boolean by derivedStateOf { pages.any { it.canScrollBackward } }
}

/** For a bar that always stays on the screen. */
@Composable
public fun rememberBarScroll(): BarScroll = remember { BarScroll(pages = mutableStateListOf(), behavior = null) }

/**
 * For a bar that leaves the screen on a scroll down and comes back on a scroll up. Only a swipe on the page itself
 * moves it, and not one in an [InnerList].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun rememberHidingBarScroll(): BarScroll {
    val pages = remember { mutableStateListOf<ScrollableState>() }
    val behavior =
        TopAppBarDefaults.enterAlwaysScrollBehavior(
            canScroll = remember(pages) { { pages.any { it.isScrollInProgress } } },
        )
    return remember(pages, behavior) { BarScroll(pages, behavior) }
}

/** Connects the pages in a `Scaffold` with the [bar] of it. */
public fun Modifier.barScroll(bar: BarScroll): Modifier {
    val connected = this then BarElement(bar.pages)
    return bar.behavior?.let { connected.nestedScroll(it.nestedScrollConnection) } ?: connected
}
