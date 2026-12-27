package org.dr460nf1r3.dragoneye.feature.query.listing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.core.ui.layout.RefreshList
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.query.R

/**
 * The rows of a list that a pull loads again. The reason why the last refresh failed is in one item with the [content],
 * because the list keeps its first item in place and a new item above it is not visible.
 */
@Composable
internal fun ListingColumn(
    loaded: FeedState.Loaded<*>,
    time: ShownTime,
    actions: ListingActions,
    insets: PaddingValues,
    rows: LazyListScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    RefreshList(
        isRefreshing = loaded.isRefreshing,
        onRefresh = actions.onRefresh,
        insets = insets,
        modifier = modifier,
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
                loaded.problem?.let { ProblemLine(it, time, actions) }
                content()
            }
        }
        rows()
    }
}

@Composable
private fun ProblemLine(
    problem: StackError,
    time: ShownTime,
    actions: ListingActions,
) {
    val explanation = problem.message().explanation
    ErrorCard(
        error = problem,
        onRetry = actions.onRefresh,
        onSignIn = actions.onSignIn,
        explanation = "$explanation ${stringResource(R.string.listing_old, timeText(time.zone).moment(time.now))}",
    )
}
