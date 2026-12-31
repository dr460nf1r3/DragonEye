package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The area below a top bar with the [insets], which a pull loads again. The [content] scrolls. The user feels the pull.
 */
@Composable
public fun RefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val pull = rememberPullToRefreshState()
    val haptics = LocalHapticFeedback.current
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onRefresh()
        },
        state = pull,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pull,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        modifier = modifier.padding(top = insets.calculateTopPadding()).fillMaxSize(),
        content = content,
    )
}

/** A list with the margins of a screen. Its items bring their own gaps, because rows and sections need another one. */
@Composable
public fun RefreshList(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 0.dp,
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    RefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, insets = insets, modifier = modifier) {
        ItemColumn(state = state, insets = insets, buttonHeight = buttonHeight, content = content)
    }
}

/** The same list for content that needs no refresh. */
@Composable
public fun ScreenList(
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    ItemColumn(
        insets = insets,
        modifier = modifier.padding(top = insets.calculateTopPadding()),
        state = state,
        content = content,
    )
}

@Composable
private fun ItemColumn(
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 0.dp,
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        state = state,
        contentPadding = screenPadding(insets, buttonHeight),
        modifier = modifier.belowBar(state).readableWidth().fillMaxSize(),
        content = content,
    )
}
