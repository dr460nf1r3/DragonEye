package org.dr460nf1r3.dragoneye.feature.logs.list

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.layout.StayAtTop
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.logs.R
import org.dr460nf1r3.dragoneye.feature.logs.screen.LogsState

/** Shows each new line while the user is at the newest one, and says with [onFollow] if this is so. */
@Composable
internal fun FollowNewest(
    state: LogsState.Open,
    list: LazyListState,
    isLineOpen: Boolean,
    onFollow: (Boolean) -> Unit,
) {
    val first = state.itemsAboveLines()
    val currentFirst by rememberUpdatedState(first)
    val isAtNewest by remember(list) {
        derivedStateOf { !list.isScrollInProgress && list.firstVisibleItemIndex <= currentFirst }
    }
    val currentOnFollow by rememberUpdatedState(onFollow)
    val isFollowing = isAtNewest && !isLineOpen
    SideEffect(isFollowing) { currentOnFollow(isFollowing) }
    StayAtTop(
        list,
        firstKey =
            state.result.answer
                ?.lines
                ?.firstOrNull()
                ?.key,
        place = first,
    )
}

/**
 * Leads to the lines that came while the user read another place. Its place is at the bottom, because it would hide the
 * editor at the top.
 */
@Composable
internal fun WaitingLines(
    count: Int,
    onShow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (count == 0) return
    FirstButton(
        text = pluralStringResource(R.plurals.logs_live_waiting, count, count),
        onClick = onShow,
        modifier = modifier.padding(bottom = MaterialTheme.spacing.sectionGap),
        icon = R.drawable.logs_live,
    )
}
