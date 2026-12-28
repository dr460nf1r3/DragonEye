package org.dr460nf1r3.dragoneye.feature.logs.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.logs.line.KeyedLine
import org.dr460nf1r3.dragoneye.core.logs.run.LogResult
import org.dr460nf1r3.dragoneye.core.logview.LogLineRow
import org.dr460nf1r3.dragoneye.core.queryview.OldResultNotice
import org.dr460nf1r3.dragoneye.core.queryview.RunError
import org.dr460nf1r3.dragoneye.core.ui.layout.RefreshList
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.feature.logs.R
import org.dr460nf1r3.dragoneye.feature.logs.screen.LogsActions
import org.dr460nf1r3.dragoneye.feature.logs.screen.LogsState
import java.time.ZoneId

private const val STATE_SHARE = 0.6f

/**
 * The editor, which is the [content], with the lines of the last run below it. The [chosen] key is null while no line
 * is open next to it.
 */
@Composable
internal fun LogList(
    state: LogsState.Open,
    zone: ZoneId,
    chosen: String?,
    list: LazyListState,
    onChoose: (String) -> Unit,
    actions: LogsActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val result = state.result
    val answer = result.answer
    val time = ShownTime(now = state.ranAt, zone = zone)
    RefreshList(
        isRefreshing = result.isRunning && answer != null,
        onRefresh = actions.onRefresh,
        insets = insets,
        modifier = modifier,
        state = list,
    ) {
        item(key = "editor") { Box(Modifier.padding(bottom = MaterialTheme.spacing.sectionGap)) { content() } }
        if (answer == null) {
            item(key = "state") { Box(Modifier.fillParentMaxHeight(STATE_SHARE)) { NoAnswer(result, actions) } }
        } else {
            problem(state, answer, actions)
            if (answer.lines.isEmpty()) {
                item(key = "state") { Box(Modifier.fillParentMaxHeight(STATE_SHARE)) { NoLines() } }
            } else {
                lines(answer) { entry ->
                    LogLineRow(
                        line = entry.line,
                        time = time,
                        isWrapped = state.settings.isWrapped,
                        onClick = { onChoose(entry.key) },
                        modifier = Modifier.marked(entry.key == chosen),
                    )
                }
                item(key = "end") { ListEnd(result, answer, actions) }
            }
        }
    }
}

@Composable
private fun NoAnswer(
    result: LogResult,
    actions: LogsActions,
) {
    val problem = result.problem
    when {
        result.isRunning -> {
            LoadingState()
        }

        problem != null -> {
            RunError(problem, onRun = actions.onRun, onSignIn = actions.links.common.onSignIn)
        }

        else -> {
            EmptyState(
                title = stringResource(R.string.logs_empty),
                explanation = stringResource(R.string.logs_empty_hint),
            )
        }
    }
}

@Composable
private fun NoLines() {
    EmptyState(title = stringResource(R.string.logs_nothing), explanation = stringResource(R.string.logs_nothing_hint))
}

private fun LazyListScope.problem(
    state: LogsState.Open,
    answer: LogResult.Answer,
    actions: LogsActions,
) {
    val problem = state.result.problem ?: return
    item(key = "problem") {
        OldResultNotice(
            problem = problem,
            oldQuery = answer.query.expression.takeIf { it != state.draft.expression },
            onRun = actions.onRun,
            onSignIn = actions.links.common.onSignIn,
            modifier = Modifier.padding(bottom = MaterialTheme.spacing.partGap),
        )
    }
}

// The list has up to 10,000 lines, so it is cut at the few gaps and not searched for each row.
private fun LazyListScope.lines(
    answer: LogResult.Answer,
    row: @Composable (KeyedLine) -> Unit,
) {
    var start = 0
    answer.paging.gaps.sorted().forEach { end ->
        items(
            answer.lines.subList(fromIndex = start, toIndex = end),
            key = { it.key },
            contentType = { KeyedLine::class },
        ) { row(it) }
        item(key = "gap $end") {
            NoticeCard(
                severity = Severity.WARNING,
                title = stringResource(R.string.logs_gap),
                explanation = stringResource(R.string.logs_gap_hint),
                modifier = Modifier.padding(vertical = MaterialTheme.spacing.itemGap),
            )
        }
        start = end
    }
    items(answer.lines.drop(start), key = { it.key }, contentType = { KeyedLine::class }) { row(it) }
}

@Composable
@ReadOnlyComposable
private fun Modifier.marked(isChosen: Boolean): Modifier =
    if (isChosen) {
        background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.extraSmall)
    } else {
        this
    }
