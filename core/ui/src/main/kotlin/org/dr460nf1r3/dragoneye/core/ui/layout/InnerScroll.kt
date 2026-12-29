package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Velocity

// Above this part of the window, there is not enough space beside the list for a swipe that moves the page.
private const val LARGEST_SHARE = 0.6f

/**
 * The rows of a panel in a page that scrolls. A swipe in it moves only the rows and never the page, also at the first
 * and the last row. If all rows are visible, the swipe moves the page.
 *
 * A list that takes most of the window would hold the user. Thus, a new swipe at its end moves the page.
 */
@Composable
public fun InnerList(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    reverseLayout: Boolean = false,
    verticalArrangement: Arrangement.Vertical = if (reverseLayout) Arrangement.Bottom else Arrangement.Top,
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        state = state,
        reverseLayout = reverseLayout,
        verticalArrangement = verticalArrangement,
        userScrollEnabled = state.hasMore,
        modifier = modifier.keepsScroll(),
        content = content,
    )
}

/** The rules of [InnerList] for content that is not a list, for example a long text. */
@Composable
public fun Modifier.innerScroll(): Modifier {
    val state = rememberScrollState()
    return keepsScroll().verticalScroll(state = state, enabled = state.hasMore)
}

/** The bar of a [page] with an [InnerList]. Only a swipe on the page itself hides or shows it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun pageScrollBehavior(page: ScrollableState): TopAppBarScrollBehavior =
    TopAppBarDefaults.enterAlwaysScrollBehavior(canScroll = remember(page) { { page.isScrollInProgress } })

private val ScrollableState.hasMore: Boolean get() = canScrollForward || canScrollBackward

@Composable
private fun Modifier.keepsScroll(): Modifier {
    val window by rememberUpdatedState(LocalWindowInfo.current.containerSize.height)
    val connection = remember { InnerScrollConnection(windowHeight = { window }) }
    return onSizeChanged { connection.height = it.height }.nestedScroll(connection)
}

/** Takes what an inner list leaves, so the page and its bar do not get it. */
private class InnerScrollConnection(
    private val windowHeight: () -> Int,
) : NestedScrollConnection {
    var height = 0
    private var hasMoved = false

    private val isKeeping get() = hasMoved || height <= windowHeight() * LARGEST_SHARE

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (consumed.y != 0f) hasMoved = true
        return if (isKeeping) Offset(x = 0f, y = available.y) else Offset.Zero
    }

    override suspend fun onPostFling(
        consumed: Velocity,
        available: Velocity,
    ): Velocity {
        val rest = if (isKeeping) Velocity(x = 0f, y = available.y) else Velocity.Zero
        hasMoved = false
        return rest
    }
}
