package org.dr460nf1r3.dragoneye.feature.alerts.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp

private val MARGIN = 16.dp

/** Scrolls below the navigation bar, and a pull loads the content again. */
@Composable
internal fun RefreshableList(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    val pull = rememberPullToRefreshState()
    val direction = LocalLayoutDirection.current
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.padding(top = insets.calculateTopPadding()).fillMaxSize(),
        state = pull,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pull,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = MARGIN + insets.calculateStartPadding(direction),
                    top = 8.dp,
                    end = MARGIN + insets.calculateEndPadding(direction),
                    bottom = MARGIN + insets.calculateBottomPadding(),
                ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxSize(),
            content = content,
        )
    }
}
