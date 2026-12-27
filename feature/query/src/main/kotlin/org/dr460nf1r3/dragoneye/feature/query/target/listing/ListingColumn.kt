package org.dr460nf1r3.dragoneye.feature.query.target.listing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorAction
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.feature.query.R

private val LINE_WIDTH = 720.dp

/**
 * The rows of a list that a pull loads again. The reason why the last refresh failed is in one item with the [content],
 * because the list keeps its first item in place and a new item above it is not visible.
 */
@Composable
internal fun ListingColumn(
    loaded: Listing.Loaded<*>,
    time: ListTime,
    actions: ListingActions,
    insets: PaddingValues,
    rows: LazyListScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    val pull = rememberPullToRefreshState()
    PullToRefreshBox(
        state = pull,
        isRefreshing = loaded.isRefreshing,
        onRefresh = actions.onRefresh,
        contentAlignment = Alignment.TopCenter,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                isRefreshing = loaded.isRefreshing,
                state = pull,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding =
                PaddingValues(
                    start = 16.dp,
                    top = 8.dp,
                    end = 16.dp,
                    bottom = 16.dp + insets.calculateBottomPadding(),
                ),
            modifier = Modifier.widthIn(max = LINE_WIDTH).fillMaxSize(),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    loaded.problem?.let { ProblemLine(it, time, actions) }
                    content()
                }
            }
            rows()
        }
    }
}

@Composable
private fun ProblemLine(
    problem: StackError,
    time: ListTime,
    actions: ListingActions,
) {
    val (color, onColor) = MaterialTheme.colorScheme.containerOf(problem.severity)
    val (title, explanation) = problem.message()
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = color,
        contentColor = onColor,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMediumEmphasized)
            Text(explanation)
            Text(stringResource(R.string.targets_old, time.date(time.loadedAt)))
            ErrorAction(problem, onRetry = actions.onRefresh, onSignIn = actions.onSignIn)
        }
    }
}
